package mx.edu.cetis117.asistencia.escuela;

public final class FingerprintId {
    public static final int MAX = 1000;

    private FingerprintId() {}

    public static Long parse(Object value) {
        String text = java.util.Objects.toString(value, "");
        if (!text.matches("[0-9]{1,4}")) return null;
        long id = Long.parseLong(text);
        return id > 0 && id <= MAX ? id : null;
    }
}
