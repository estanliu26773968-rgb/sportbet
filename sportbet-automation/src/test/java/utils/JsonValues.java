package utils;

public final class JsonValues {

    private JsonValues() {
    }

    public static long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            throw new IllegalArgumentException("Expected numeric value but was null");
        }
        return Long.parseLong(value.toString());
    }

    public static int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return 0;
        }
        return Integer.parseInt(value.toString());
    }

    public static int apiCode(Object code) {
        return asInt(code);
    }
}
