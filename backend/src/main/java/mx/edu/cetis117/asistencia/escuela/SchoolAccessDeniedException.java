package mx.edu.cetis117.asistencia.escuela;

public class SchoolAccessDeniedException extends RuntimeException {
    public SchoolAccessDeniedException() {
        super("Operación escolar fuera del alcance autorizado.");
    }
}
