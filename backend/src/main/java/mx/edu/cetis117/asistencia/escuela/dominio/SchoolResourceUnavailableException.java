package mx.edu.cetis117.asistencia.escuela.dominio;

public final class SchoolResourceUnavailableException extends IllegalArgumentException {
    public SchoolResourceUnavailableException() {
        super("El recurso referenciado no está disponible.");
    }
}
