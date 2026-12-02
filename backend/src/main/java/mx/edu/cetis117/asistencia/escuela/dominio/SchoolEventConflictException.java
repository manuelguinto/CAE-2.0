package mx.edu.cetis117.asistencia.escuela.dominio;

public final class SchoolEventConflictException extends IllegalArgumentException {
    public SchoolEventConflictException() {
        super("El evento ya existe con datos distintos.");
    }
}
