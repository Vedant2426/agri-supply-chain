package com.vpkbiet.agri.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A row of the {@code orders} table, joined with buyer, farmer and crop
 * names for display.
 */
public record Order(
        int orderId,
        int buyerId,
        String buyerName,
        int farmerId,
        String farmerName,
        int cropId,
        String cropName,
        BigDecimal quantity,
        LocalDate orderDate,
        String status) {
}
