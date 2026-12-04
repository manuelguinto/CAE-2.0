package mx.edu.cetis117.asistencia.escuela.rest;

import mx.edu.cetis117.asistencia.escuela.SchoolAccessDeniedException;
import mx.edu.cetis117.asistencia.escuela.SchoolPermissionDeniedException;
import mx.edu.cetis117.asistencia.escuela.rest.auth.InvalidSchoolCredentialException;
import org.slf4j.Logger;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolResourceUnavailableException;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolEventConflictException;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "mx.edu.cetis117.asistencia.escuela.rest")
final class SchoolRestErrors {
    @ExceptionHandler(mx.edu.cetis117.asistencia.escuela.rest.onboarding.OnboardingValidationException.class)
    ResponseEntity<java.util.Map<String, String>> onboardingInput(
            mx.edu.cetis117.asistencia.escuela.rest.onboarding.OnboardingValidationException exception) {
        return ResponseEntity.badRequest().contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(java.util.Map.of("error", "campo_invalido", "mensaje", exception.getMessage()));
    }

    private static final Logger LOG = LoggerFactory.getLogger(SchoolRestErrors.class);

    @ExceptionHandler(InvalidSchoolCredentialException.class)
    ResponseEntity<ErrorBody> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(new ErrorBody("identidad_no_valida"));
    }

    @ExceptionHandler(SchoolPermissionDeniedException.class)
    ResponseEntity<ErrorBody> forbidden() {
        return error(HttpStatus.FORBIDDEN, "permiso_insuficiente");
    }

    @ExceptionHandler({SchoolAccessDeniedException.class, SchoolResourceUnavailableException.class})
    ResponseEntity<ErrorBody> notFound() {
        return error(HttpStatus.NOT_FOUND, "recurso_no_disponible");
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class, org.springframework.web.bind.ServletRequestBindingException.class})
    ResponseEntity<ErrorBody> badRequest() {
        return error(HttpStatus.BAD_REQUEST, "solicitud_invalida");
    }

    @ExceptionHandler(SchoolEventConflictException.class)
    ResponseEntity<ErrorBody> conflict() {
        return error(HttpStatus.CONFLICT, "conflicto");
    }

    @ExceptionHandler(InvalidSchoolCsvException.class)
    ResponseEntity<ErrorBody> invalidCsv() {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "archivo_o_referencia_invalida");
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorBody> status(ResponseStatusException exception) {
        return switch (exception.getStatusCode().value()) {
            case 400 -> badRequest();
            case 403 -> forbidden();
            case 404 -> notFound();
            case 409 -> error(HttpStatus.CONFLICT,
                    "codigo_en_uso".equals(exception.getReason()) ? "codigo_en_uso" : "conflicto");
            case 422 -> error(HttpStatus.UNPROCESSABLE_ENTITY, "referencia_invalida");
            case 429 -> error(HttpStatus.TOO_MANY_REQUESTS, "demasiados_intentos");
            case 503 -> error(HttpStatus.SERVICE_UNAVAILABLE, "servicio_no_disponible");
            default -> failure(exception);
        };
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> failure(Exception exception) {
        LOG.warn("Operación REST escolar no completada ({})", exception.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "servicio_no_disponible");
    }

    private static ResponseEntity<ErrorBody> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(new ErrorBody(code));
    }

    record ErrorBody(String error) {}
}



