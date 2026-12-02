package mx.edu.cetis117.asistencia.escuela.rest.auth;

import mx.edu.cetis117.asistencia.escuela.SchoolPrincipal;

/** Verifies the credential before minting a trusted principal for the school services. */
@FunctionalInterface
public interface SchoolCredentialVerifier {
    SchoolPrincipal verify(String token);
}
