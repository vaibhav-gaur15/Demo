package com.example.challenge.orders;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderProcessor {

    private static final BigDecimal DISCOUNT_THRESHOLD = new BigDecimal("500.00");
    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.10");
    private static final int EXPECTED_FIELDS = 6;

    private final Path errorsLogPath;

    public OrderProcessor(Path errorsLogPath) {
        this.errorsLogPath = errorsLogPath;
    }

    public OrderProcessor() {
        this(Path.of("errors.log"));
    }

    public List<CustomerSummary> processFile(Path inputPath) throws IOException {
        List<Order> validOrders = new ArrayList<>();
        List<String> lines = Files.readAllLines(inputPath);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            parseLine(line, i + 1).ifPresent(validOrders::add);
        }

        return buildSummary(validOrders);
    }

    private java.util.Optional<Order> parseLine(String line, int lineNumber) {
        if (line == null || line.isBlank()) {
            return java.util.Optional.empty();
        }

        String[] parts = line.split("\\|", -1);
        if (parts.length != EXPECTED_FIELDS) {
            logMalformed(line, lineNumber, "Expected " + EXPECTED_FIELDS + " fields, got " + parts.length);
            return java.util.Optional.empty();
        }

        try {
            String orderId = parts[0].trim();
            String customerName = parts[1].trim();
            String productName = parts[2].trim();
            int quantity = Integer.parseInt(parts[3].trim());
            BigDecimal unitPrice = new BigDecimal(parts[4].trim());
            LocalDate orderDate = LocalDate.parse(parts[5].trim());

            if (quantity <= 0 || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                logMalformed(line, lineNumber, "Invalid quantity or unit price");
                return java.util.Optional.empty();
            }

            return java.util.Optional.of(new Order(orderId, customerName, productName, quantity, unitPrice, orderDate));
        } catch (NumberFormatException | DateTimeParseException e) {
            logMalformed(line, lineNumber, e.getMessage());
            return java.util.Optional.empty();
        }
    }

    private void logMalformed(String line, int lineNumber, String reason) {
        String message = String.format("Line %d: %s - Raw: %s%n", lineNumber, reason, line);
        log.warn("Malformed record: {}", message.trim());
        try {
            Files.writeString(errorsLogPath, message, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.error("Failed to write to errors.log", e);
        }
    }

    private List<CustomerSummary> buildSummary(List<Order> orders) {
        Map<String, List<Order>> byCustomer = orders.stream()
                .collect(Collectors.groupingBy(Order::customerName));

        return byCustomer.entrySet().stream()
                .map(e -> summarize(e.getKey(), e.getValue()))
                .sorted((a, b) -> a.customer().compareTo(b.customer()))
                .toList();
    }

    private CustomerSummary summarize(String customer, List<Order> customerOrders) {
        int orderCount = (int) customerOrders.stream().map(Order::orderId).distinct().count();
        int itemCount = customerOrders.stream().mapToInt(Order::quantity).sum();

        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;

        for (Order order : customerOrders) {
            BigDecimal lineTotal = order.lineTotal();
            gross = gross.add(lineTotal);

            if (lineTotal.compareTo(DISCOUNT_THRESHOLD) > 0) {
                BigDecimal lineDiscount = lineTotal.multiply(DISCOUNT_RATE).setScale(2, RoundingMode.HALF_UP);
                discount = discount.add(lineDiscount);
            }
        }

        BigDecimal net = gross.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        gross = gross.setScale(2, RoundingMode.HALF_UP);
        discount = discount.setScale(2, RoundingMode.HALF_UP);

        return new CustomerSummary(customer, orderCount, itemCount, gross, discount, net);
    }

    public String formatReport(List<CustomerSummary> summaries) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-20s %8s %8s %12s %12s %12s%n",
                "Customer", "Orders", "Items", "Gross", "Discount", "Net"));
        sb.append("-".repeat(72)).append("\n");

        for (CustomerSummary s : summaries) {
            sb.append(String.format("%-20s %8d %8d %12s %12s %12s%n",
                    s.customer(), s.orders(), s.items(),
                    "$" + s.gross(), "$" + s.discount(), "$" + s.net()));
        }

        return sb.toString();
    }
}
