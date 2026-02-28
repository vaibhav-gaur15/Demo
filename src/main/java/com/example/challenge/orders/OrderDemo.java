package com.example.challenge.orders;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderDemo {

    public static void main(String[] args) {
        Path inputPath = Path.of("orders.txt");
        Path reportPath = Path.of("report.txt");
        Path errorsPath = Path.of("errors.log");

        if (!Files.exists(inputPath)) {
            log.error("Input file not found: {}", inputPath.toAbsolutePath());
            System.err.println("Create orders.txt with pipe-delimited data: OrderID|CustomerName|ProductName|Quantity|UnitPrice|OrderDate");
            return;
        }

        OrderProcessor processor = new OrderProcessor(errorsPath);

        try {
            List<CustomerSummary> summaries = processor.processFile(inputPath);
            String report = processor.formatReport(summaries);

            Files.writeString(reportPath, report);
            log.info("Report written to {}", reportPath.toAbsolutePath());
            System.out.println(report);
        } catch (IOException e) {
            log.error("Failed to process orders", e);
            throw new RuntimeException(e);
        }
    }
}
