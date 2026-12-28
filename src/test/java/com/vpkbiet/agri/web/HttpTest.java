package com.vpkbiet.agri.web;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HttpTest {

    @Test
    void parsesAndDecodesFormParameters() {
        Map<String, String> parsed = Http.parseForm("name=Ramesh%20Patil&village=Malegaon+Bk&empty=");
        assertEquals("Ramesh Patil", parsed.get("name"));
        assertEquals("Malegaon Bk", parsed.get("village"));
        assertEquals("", parsed.get("empty"));
        assertTrue(Http.parseForm(null).isEmpty());
    }
}
