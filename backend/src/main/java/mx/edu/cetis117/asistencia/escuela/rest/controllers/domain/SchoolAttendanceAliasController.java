package mx.edu.cetis117.asistencia.escuela.rest.controllers.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
final class SchoolAttendanceAliasController {
    private final SchoolDomainController attendance;

    SchoolAttendanceAliasController(SchoolDomainController attendance) {
        this.attendance = attendance;
    }

    @PostMapping(value = "/api/asistencia/registrar", consumes = MediaType.APPLICATION_JSON_VALUE)
    Map<String, String> registrar(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                                  @RequestBody JsonNode body) {
        if (!(body instanceof ObjectNode input)) throw new IllegalArgumentException("Se requiere una solicitud de asistencia.");
        ObjectNode event = input.deepCopy();
        JsonNode school = event.remove("escuelaId");
        if (school == null || !school.isTextual() || school.asText().isBlank()) {
            throw new IllegalArgumentException("Se requiere escuelaId.");
        }
        return attendance.registrarEvento(authorization, school.asText(), event);
    }
}
