package com.vpkbiet.agri.web;

import com.vpkbiet.agri.model.Farmer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonTest {

    @Test
    void serialisesRecordsMapsAndEscapesText() {
        assertEquals("{\"farmerId\":1,\"name\":\"A \\\"B\\\"\",\"phone\":\"9822014501\","
                        + "\"address\":\"Line1\\nLine2\",\"village\":\"Nira\"}",
                Json.write(new Farmer(1, "A \"B\"", "9822014501", "Line1\nLine2", "Nira")));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("qty", new BigDecimal("12.50"));
        m.put("date", LocalDate.parse("2026-07-15"));
        m.put("ok", true);
        m.put("items", List.of(1, 2));
        assertEquals("{\"qty\":12.50,\"date\":\"2026-07-15\",\"ok\":true,\"items\":[1,2]}",
                Json.write(m));
    }

    @Test
    void errorBodyIncludesSuccessFalse() {
        assertTrue(Json.error("Bad input").contains("\"success\":false"));
        assertTrue(Json.error("Bad input").contains("\"error\":\"Bad input\""));
    }
}
