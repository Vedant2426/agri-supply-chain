package com.vpkbiet.agri.model;

/** A row of the {@code buyer} table. */
public record Buyer(
        int buyerId,
        String buyerName,
        String phone,
        String address) {
}
