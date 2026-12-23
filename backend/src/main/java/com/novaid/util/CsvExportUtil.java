package com.novaid.util;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * RFC-4180 compliant CSV builder with formula-injection neutralization.
 */
public final class CsvExportUtil {

    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private CsvExportUtil() {
    }

    public static byte[] toUtf8Csv(List<String> headers, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, headers);
        for (List<String> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static String escapeCell(String rawValue) {
        if (rawValue == null) {
            return "\"\"";
        }
        String sanitized = neutralizeFormula(rawValue)
                .replace("\r\n", " ")
                .replace('\r', ' ')
                .replace('\n', ' ');
        String quoted = sanitized.replace("\"", "\"\"");
        return "\"" + quoted + "\"";
    }

    private static void appendRow(StringBuilder sb, List<String> columns) {
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCell(columns.get(i)));
        }
        sb.append("\r\n");
    }

    private static String neutralizeFormula(String value) {
        if (value.isEmpty()) {
            return value;
        }
        String trimmedLeading = value.stripLeading();
        if (FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0
                || (!trimmedLeading.isEmpty() && FORMULA_PREFIXES.indexOf(trimmedLeading.charAt(0)) >= 0)) {
            return "'" + value;
        }
        return value;
    }
}
