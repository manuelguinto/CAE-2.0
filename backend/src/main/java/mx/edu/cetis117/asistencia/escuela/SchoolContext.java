package mx.edu.cetis117.asistencia.escuela;

import java.util.Objects;

public final class SchoolContext {
    private final SchoolPrincipal principal;
    private final String escuelaId;
    private final SchoolPermission permission;

    SchoolContext(SchoolPrincipal principal, String escuelaId, SchoolPermission permission) {
        this.principal = Objects.requireNonNull(principal);
        this.escuelaId = SchoolPrincipal.documentId(escuelaId);
        this.permission = Objects.requireNonNull(permission);
    }

    SchoolPrincipal principal() { return principal; }
    public String escuelaId() { return escuelaId; }
    public String actorId() { return principal.actorId(); }
    public SchoolPermission permission() { return permission; }

    public void require(SchoolPermission expected) {
        if (permission != expected) {
            throw new SchoolAccessDeniedException();
        }
    }
}
