package com.vpkbiet.agri.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A row of the {@code production} table, joined with the farmer and crop
 * names so the user interface can show readable labels.
 */
public record Production(
        int productionId,
        int farmerId,
        String farmerName,
        int cropId,
        String cropName,
        BigDecimal quantity,
        LocalDate productionDate) {
}
