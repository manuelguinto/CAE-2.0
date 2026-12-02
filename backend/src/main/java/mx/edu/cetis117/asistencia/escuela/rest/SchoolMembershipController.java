package mx.edu.cetis117.asistencia.escuela.rest;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.edu.cetis117.asistencia.escuela.SchoolAccess;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.administracion.SchoolAdministration;
import mx.edu.cetis117.asistencia.escuela.rest.auth.SchoolRestAuth;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_MEMBRESIAS;

@RestController
@RequestMapping("/api/v2/escuelas/{escuelaId}/membresias")
final class SchoolMembershipController {
    private static final Set<String> FIELDS = Set.of("uid", "rol", "activo", "gruposAsignados", "permisos", "version");
    private final SchoolRestAuth auth;
    private final SchoolAccess access;
    private final SchoolAdministration administration;
    private final ObjectMapper json;

    SchoolMembershipController(SchoolRestAuth auth, SchoolAccess access,
                               SchoolAdministration administration, ObjectMapper json) {
        this.auth = auth;
        this.access = access;
        this.administration = administration;
        this.json = json;
    }

    @GetMapping
    Map<String, Map<String, Object>> listar(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        administration.listarMembresias(context(authorization, escuelaId)).forEach((id, doc) -> {
            Map<String, Object> projection = new LinkedHashMap<>();
            FIELDS.forEach(field -> {
                if (doc.containsKey(field)) {
                    projection.put(field, doc.get(field));
                }
            });
            result.put(id, projection);
        });
        return result;
    }

    @PutMapping("/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void guardar(@PathVariable String escuelaId, @PathVariable String uid,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody JsonNode request) {
        var context = context(authorization, escuelaId);
        if (!request.isObject() || !request.path("rol").isTextual() || !request.path("activo").isBoolean()
                || !strings(request.path("permisos")) || !strings(request.path("grupos"))) {
            throw new IllegalArgumentException("Solicitud inválida.");
        }
        try {
            administration.guardarMembresia(context, uid, json.readerFor(SchoolAdministration.Membresia.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(request));
        } catch (IOException exception) {
            throw new IllegalArgumentException("Solicitud inválida.");
        }
    }

    private static boolean strings(JsonNode list) {
        if (!list.isArray() || list.size() > 100) {
            return false;
        }
        for (JsonNode item : list) {
            if (!item.isTextual() || item.asText().isBlank()) {
                return false;
            }
        }
        return true;
    }

    private SchoolContext context(String authorization, String escuelaId) {
        return access.authorize(auth.authenticateHuman(authorization), escuelaId, GESTIONAR_MEMBRESIAS);
    }
}
