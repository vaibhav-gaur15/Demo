package com.example.challenge.orders;

import java.math.BigDecimal;

/**
 * Summary record for the report grouped by customer.
 */
public record CustomerSummary(
        String customer,
        int orders,
        int items,
        BigDecimal gross,
        BigDecimal discount,
        BigDecimal net
) {}
