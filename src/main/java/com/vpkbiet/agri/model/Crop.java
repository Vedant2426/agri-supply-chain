package com.vpkbiet.agri.model;

/** A row of the {@code crop} table. */
public record Crop(
        int cropId,
        String cropName,
        String category,
        String season) {
}
