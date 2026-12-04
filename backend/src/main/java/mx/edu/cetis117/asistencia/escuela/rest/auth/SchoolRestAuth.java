package mx.edu.cetis117.asistencia.escuela.rest.auth;

import mx.edu.cetis117.asistencia.escuela.SchoolPrincipal;
import mx.edu.cetis117.asistencia.escuela.rest.onboarding.OnboardingService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class SchoolRestAuth {
    private static final String BEARER = "Bearer ";
    private static final int MAX_TOKEN_LENGTH = 8192;

    private final List<SchoolCredentialVerifier> verifiers;

    public SchoolRestAuth(List<SchoolCredentialVerifier> verifiers) {
        this.verifiers = List.copyOf(verifiers);
    }

    public SchoolPrincipal authenticate(String authorizationHeader) {
        if (authorizationHeader == null
                || !authorizationHeader.regionMatches(true, 0, BEARER, 0, BEARER.length())
                || authorizationHeader.length() <= BEARER.length()
                || authorizationHeader.length() > BEARER.length() + MAX_TOKEN_LENGTH) {
            throw new InvalidSchoolCredentialException();
        }
        String token = authorizationHeader.substring(BEARER.length());
        if (token.chars().anyMatch(ch -> ch <= ' ' || ch >= '\u007f')) {
            throw new InvalidSchoolCredentialException();
        }
        boolean onboarded = token.startsWith(OnboardingService.TOKEN_PREFIX);
        var candidates = verifiers.stream()
                .filter(verifier -> (verifier instanceof OnboardingService) == onboarded).toList();
        if (candidates.size() != 1) {
            throw new InvalidSchoolCredentialException();
        }
        SchoolPrincipal principal = candidates.getFirst().verify(token);
        if (principal == null) {
            throw new InvalidSchoolCredentialException();
        }
        return principal;
    }

    public SchoolPrincipal authenticateHuman(String authorizationHeader) {
        SchoolPrincipal principal = authenticate(authorizationHeader);
        if (principal.kind() != SchoolPrincipal.Kind.PERSONA) {
            throw new InvalidSchoolCredentialException();
        }
        return principal;
    }
}
