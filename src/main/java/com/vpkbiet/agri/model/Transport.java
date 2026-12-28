package com.vpkbiet.agri.model;

import java.time.LocalDate;

/**
 * A row of the {@code transport} table, joined with the order's buyer and
 * crop so the table reads naturally on screen.
 */
public record Transport(
        int transportId,
        int orderId,
        String buyerName,
        String cropName,
        String vehicleNo,
        String driverName,
        String source,
        String destination,
        LocalDate transportDate,
        String deliveryStatus) {
}
