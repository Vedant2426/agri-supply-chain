package com.vpkbiet.agri.db;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SchemaInitializerTest {

    @Test
    void splitStatementsHandlesCommentsAndQuotedSemicolons() {
        String script = """
                -- first comment; with semicolon
                CREATE TABLE a (x VARCHAR(20) COMMENT 'hi; there');
                /* block ; comment */
                INSERT INTO a VALUES ('it''s; ok', 'back\\\\;slash');
                """;
        List<String> statements = SchemaInitializer.splitStatements(script);
        assertEquals(2, statements.size());
        assertTrue(statements.get(0).startsWith("CREATE TABLE a"));
        assertTrue(statements.get(0).contains("'hi; there'"));
        assertTrue(statements.get(1).contains("'it''s; ok'"));
        assertTrue(statements.get(1).contains("'back\\\\;slash'"));
    }
}
