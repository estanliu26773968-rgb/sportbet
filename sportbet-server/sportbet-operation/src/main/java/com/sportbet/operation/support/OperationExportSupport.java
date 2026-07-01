package com.sportbet.operation.support;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class OperationExportSupport {

    private OperationExportSupport() {
    }

    public static byte[] toCsv(String[] headers, List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append(String.join(",", headers)).append('\n');
        for (String[] row : rows) {
            sb.append(java.util.Arrays.stream(row)
                    .map(OperationExportSupport::escapeCsv)
                    .collect(Collectors.joining(","))).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static <T> List<String[]> mapRows(List<T> records, Function<T, String[]> mapper) {
        return records.stream().map(mapper).collect(Collectors.toList());
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
