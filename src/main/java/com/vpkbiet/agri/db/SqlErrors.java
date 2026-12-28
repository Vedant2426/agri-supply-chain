package com.vpkbiet.agri.db;

import com.vpkbiet.agri.web.ApiException;

import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns raw {@link SQLException}s into messages a user can act on.
 *
 * <p>MySQL reports constraint problems with specific error codes; mapping
 * them here keeps every DAO free of try/catch noise while still surfacing
 * meaningful feedback such as "this crop is still used by production".
 * Unmapped errors are logged on the server and reported to the client with a
 * generic message so internal SQL details are never exposed.
 */
public final class SqlErrors {

    private static final Pattern DUPLICATE = Pattern.compile("Duplicate entry '([^']*)' for key '([^']*)'");
    private static final Pattern FK_NAME = Pattern.compile("CONSTRAINT `([^`]+)`");

    private SqlErrors() {
    }

    public static ApiException translate(SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();

        return switch (e.getErrorCode()) {
            case 1062 -> {
                Matcher m = DUPLICATE.matcher(message);
                String value = m.find() ? m.group(1) : "this value";
                yield ApiException.conflict("The value \"" + value + "\" already exists and must be unique.");
            }
            case 1451 -> ApiException.conflict(
                    "This record is still referenced by other rows and cannot be deleted. "
                            + "Delete the dependent records first.");
            case 1452 -> ApiException.badRequest(
                    "A related record was not found. Please pick an existing farmer, crop, buyer or order.");
            case 1048 -> ApiException.badRequest("A required value was missing from the request.");
            case 1264 -> ApiException.badRequest("A number is outside the range allowed by the column.");
            case 3819 -> ApiException.badRequest("A database rule was violated: " + cleanConstraint(message));
            case 1406 -> ApiException.badRequest("One of the text values is too long for its column.");
            default -> {
                System.err.println("Unmapped SQLException (" + e.getErrorCode() + "): " + message);
                yield new ApiException(500, "Database error. Check the server logs for details.");
            }
        };
    }

    private static String cleanConstraint(String message) {
        Matcher m = FK_NAME.matcher(message);
        if (m.find()) {
            return m.group(1).replace('_', ' ');
        }
        int idx = message.indexOf("Check constraint");
        return idx >= 0 ? message.substring(idx) : message;
    }
}
