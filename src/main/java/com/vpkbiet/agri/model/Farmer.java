package com.vpkbiet.agri.model;

/** A row of the {@code farmer} table. */
public record Farmer(
        int farmerId,
        String name,
        String phone,
        String address,
        String village) {
}
