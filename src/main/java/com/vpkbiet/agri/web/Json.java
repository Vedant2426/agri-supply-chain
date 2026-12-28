package com.vpkbiet.agri.web;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal JSON writer.
 *
 * <p>The project only needs to produce JSON, never to parse it: form data
 * arrives as {@code application/x-www-form-urlencoded}, which is handled by
 * {@link Http}. Keeping the writer here avoids pulling a JSON library into a
 * project whose point is to demonstrate JDBC and SQL.
 */
public final class Json {

    private static final Map<Class<?>, RecordComponent[]> COMPONENT_CACHE = new ConcurrentHashMap<>();

    private Json() {
    }

    public static String write(Object value) {
        StringBuilder sb = new StringBuilder(256);
        append(sb, value);
        return sb.toString();
    }

    private static void append(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String s) {
            quote(sb, s);
        } else if (v instanceof Boolean || v instanceof Integer || v instanceof Long
                || v instanceof Short || v instanceof Byte) {
            sb.append(v);
        } else if (v instanceof BigDecimal bd) {
            sb.append(bd.toPlainString());
        } else if (v instanceof Number n) {
            sb.append(n);
        } else if (v instanceof LocalDate d) {
            quote(sb, d.toString());
        } else if (v instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                quote(sb, String.valueOf(e.getKey()));
                sb.append(':');
                append(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof Iterable<?> it) {
            sb.append('[');
            boolean first = true;
            for (Object o : it) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                append(sb, o);
            }
            sb.append(']');
        } else if (v instanceof Object[] arr) {
            sb.append('[');
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                append(sb, arr[i]);
            }
            sb.append(']');
        } else if (v.getClass().isRecord()) {
            append(sb, toMap(v));
        } else {
            quote(sb, v.toString());
        }
    }

    /** Converts a record to a Map so its components become JSON properties. */
    private static Map<String, Object> toMap(Object record) {
        Map<String, Object> map = new LinkedHashMap<>();
        RecordComponent[] comps = COMPONENT_CACHE.computeIfAbsent(record.getClass(),
                Class::getRecordComponents);
        try {
            for (RecordComponent rc : comps) {
                map.put(rc.getName(), rc.getAccessor().invoke(record));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot serialise record " + record.getClass(), e);
        }
        return map;
    }

    /** Builds a small {@code {"error": "..."}} body. */
    public static String error(String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", message);
        m.put("success", false);
        return write(m);
    }

    private static void quote(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20 || c > 0x7E) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
