package com.example.challenge.orders;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a parsed order line from the pipe-delimited file.
 */
public record Order(
        String orderId,
        String customerName,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        LocalDate orderDate
) {
    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
