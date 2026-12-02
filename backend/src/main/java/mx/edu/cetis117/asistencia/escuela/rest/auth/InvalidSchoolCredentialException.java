package mx.edu.cetis117.asistencia.escuela.rest.auth;

public final class InvalidSchoolCredentialException extends RuntimeException {
    public InvalidSchoolCredentialException() {
        super("Credencial ausente o inválida.");
    }
}
