package com.vpkbiet.agri.dao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransportDaoTest {

    @Test
    void ordersWithoutTransportConditionIsParenthesised() {
        String withInclude = TransportDao.ordersWithoutTransportSql(7);
        assertTrue(withInclude.contains(
                "WHERE (o.Order_ID NOT IN (SELECT Order_ID FROM transport)\n    OR o.Order_ID = ?)"),
                "OR must be inside the parentheses so only free orders plus the edited order are returned: " + withInclude);

        String withoutInclude = TransportDao.ordersWithoutTransportSql(null);
        assertTrue(withoutInclude.contains("WHERE (o.Order_ID NOT IN (SELECT Order_ID FROM transport)"));
        assertFalse(withoutInclude.contains("OR o.Order_ID = ?"));
    }
}
