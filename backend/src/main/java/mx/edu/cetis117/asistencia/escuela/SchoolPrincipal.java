package mx.edu.cetis117.asistencia.escuela;

import java.util.regex.Pattern;

public final class SchoolPrincipal {
    public enum Kind { PERSONA, DISPOSITIVO }

    private static final Pattern DOCUMENT_ID = Pattern.compile("[a-zA-Z0-9_-][a-zA-Z0-9_.:@-]{0,511}");

    private final Kind kind;
    private final String actorId;
    private final String escuelaId;
    private final long versionCredencial;

    private SchoolPrincipal(Kind kind, String actorId, String escuelaId, long versionCredencial) {
        this.kind = kind;
        this.actorId = documentId(actorId);
        this.escuelaId = escuelaId;
        this.versionCredencial = versionCredencial;
    }

    /** Adapter boundary. Call only after verifying the person's authentication. */
    public static SchoolPrincipal personaVerificada(String uid) {
        return new SchoolPrincipal(Kind.PERSONA, uid, null, 0);
    }

    /** Adapter boundary. Call only with claims taken from a verified device credential. */
    public static SchoolPrincipal dispositivoVerificado(String idDispositivo, String escuelaId, long versionCredencial) {
        if (versionCredencial < 1) {
            throw new SchoolAccessDeniedException();
        }
        return new SchoolPrincipal(Kind.DISPOSITIVO, idDispositivo, documentId(escuelaId), versionCredencial);
    }

    static String documentId(String value) {
        if (value == null || !DOCUMENT_ID.matcher(value).matches()
                || (value.startsWith("__") && value.endsWith("__"))) {
            throw new IllegalArgumentException("Identificador inválido.");
        }
        return value;
    }

    public Kind kind() { return kind; }
    public String actorId() { return actorId; }
    String escuelaId() { return escuelaId; }
    long versionCredencial() { return versionCredencial; }
}
