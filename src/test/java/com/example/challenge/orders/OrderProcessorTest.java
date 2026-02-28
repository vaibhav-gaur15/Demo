package com.example.challenge.orders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderProcessorTest {

    @TempDir
    Path tempDir;

    private Path errorsLog;
    private OrderProcessor processor;

    @BeforeEach
    void setUp() {
        errorsLog = tempDir.resolve("errors.log");
        processor = new OrderProcessor(errorsLog);
    }

    @Nested
    @DisplayName("parseLine / processFile")
    class ParsingTests {

        @Test
        void parsesValidLine() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, "ORD001|Acme Corp|Widget A|10|25.00|2025-01-15\n");

            List<CustomerSummary> summaries = processor.processFile(input);

            assertThat(summaries).hasSize(1);
            assertThat(summaries.get(0).customer()).isEqualTo("Acme Corp");
            assertThat(summaries.get(0).gross()).isEqualByComparingTo(new BigDecimal("250.00"));
        }

        @Test
        void appliesTenPercentDiscountForLineTotalOver500() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, "ORD001|Acme Corp|Widget A|1|600.00|2025-01-15\n");

            List<CustomerSummary> summaries = processor.processFile(input);

            assertThat(summaries).hasSize(1);
            assertThat(summaries.get(0).gross()).isEqualByComparingTo(new BigDecimal("600.00"));
            assertThat(summaries.get(0).discount()).isEqualByComparingTo(new BigDecimal("60.00"));
            assertThat(summaries.get(0).net()).isEqualByComparingTo(new BigDecimal("540.00"));
        }

        @Test
        void noDiscountForLineTotal500OrLess() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, "ORD001|Acme Corp|Widget A|2|250.00|2025-01-15\n");

            List<CustomerSummary> summaries = processor.processFile(input);

            assertThat(summaries).hasSize(1);
            assertThat(summaries.get(0).discount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(summaries.get(0).net()).isEqualByComparingTo(new BigDecimal("500.00"));
        }

        @Test
        void logsMalformedRecordToErrorsLog() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, "ORD001|Acme Corp|Widget A|not-a-number|25.00|2025-01-15\n");

            processor.processFile(input);

            assertThat(errorsLog).exists();
            assertThat(Files.readString(errorsLog)).contains("not-a-number").contains("Line 1");
        }

        @Test
        void skipsMalformedRecordAndProcessesValidOnes() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, """
                    ORD001|Acme Corp|Widget A|10|25.00|2025-01-15
                    bad|record
                    ORD002|Beta Inc|Gadget|5|10.00|2025-01-16
                    """);

            List<CustomerSummary> summaries = processor.processFile(input);

            assertThat(summaries).hasSize(2);
            assertThat(Files.readString(errorsLog)).contains("Line 2");
        }

        @Test
        void groupsByCustomer() throws IOException {
            Path input = tempDir.resolve("orders.txt");
            Files.writeString(input, """
                    ORD001|Acme Corp|Widget A|10|25.00|2025-01-15
                    ORD002|Acme Corp|Widget B|5|20.00|2025-01-16
                    ORD003|Beta Inc|Gadget|1|100.00|2025-01-17
                    """);

            List<CustomerSummary> summaries = processor.processFile(input);

            assertThat(summaries).hasSize(2);

            CustomerSummary acme = summaries.stream().filter(s -> s.customer().equals("Acme Corp")).findFirst().orElseThrow();
            assertThat(acme.orders()).isEqualTo(2);
            assertThat(acme.items()).isEqualTo(15);
            assertThat(acme.gross()).isEqualByComparingTo(new BigDecimal("350.00"));
        }
    }

    @Nested
    @DisplayName("formatReport")
    class ReportFormatTests {

        @Test
        void formatsReportWithHeaders() {
            List<CustomerSummary> summaries = List.of(
                    new CustomerSummary("Acme", 1, 10, new BigDecimal("250.00"), BigDecimal.ZERO, new BigDecimal("250.00"))
            );

            String report = processor.formatReport(summaries);

            assertThat(report).contains("Customer").contains("Orders").contains("Items").contains("Gross").contains("Discount").contains("Net");
            assertThat(report).contains("Acme").contains("250.00");
        }
    }

    @Nested
    @DisplayName("Order record")
    class OrderRecordTests {

        @Test
        void lineTotalCalculatesCorrectly() {
            Order order = new Order("ORD1", "Customer", "Product", 5, new BigDecimal("10.00"), java.time.LocalDate.now());
            assertThat(order.lineTotal()).isEqualByComparingTo(new BigDecimal("50.00"));
        }
    }
}
