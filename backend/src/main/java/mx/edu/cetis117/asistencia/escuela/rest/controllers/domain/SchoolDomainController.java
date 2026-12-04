package mx.edu.cetis117.asistencia.escuela.rest.controllers.domain;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.Timestamp;
import mx.edu.cetis117.asistencia.escuela.SchoolAccess;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.FingerprintId;
import mx.edu.cetis117.asistencia.escuela.administracion.SchoolAdministration;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.Ambito;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.Autorizacion;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.Direccion;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.EventoAsistencia;
import mx.edu.cetis117.asistencia.escuela.rest.auth.SchoolRestAuth;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_ALUMNOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_AUTORIZACIONES;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_GRUPOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_HORARIOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.GESTIONAR_SUSPENSIONES;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.LEER;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.REGISTRAR_ASISTENCIA;

@RestController
@RequestMapping(path = "/api/v2/escuelas/{escuelaId}", produces = MediaType.APPLICATION_JSON_VALUE)
public final class SchoolDomainController {

    private final SchoolRestAuth authentication;
    private final SchoolAccess access;
    private final SchoolDomainService domain;
    private final SchoolAdministration administration;
    private final ObjectMapper json;

    public SchoolDomainController(SchoolRestAuth authentication, SchoolAccess access,
            SchoolDomainService domain, SchoolAdministration administration, ObjectMapper json) {
        this.authentication = authentication;
        this.access = access;
        this.domain = domain;
        this.administration = administration;
        this.json = json;
    }

    @GetMapping("/grupos")
    public Map<String, Map<String, Object>> grupos(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId) {
        return domain.listarGrupos(humanContext(authorization, escuelaId, LEER));
    }

    @GetMapping("/grupos/estado-salida")
    public java.util.List<SchoolDomainService.EstadoSalidaGrupo> estadoSalidaGrupos(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId) {
        return domain.estadoSalidaGrupos(humanContext(authorization, escuelaId, SchoolPermission.MONITOREAR), Instant.now());
    }

    @PutMapping(value = "/grupos/{grupoId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guardarGrupo(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String grupoId, @RequestBody JsonNode request) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_GRUPOS);
        GrupoBody body = body(request, GrupoBody.class, "nombre");
        domain.guardarGrupo(context, grupoId, body.nombre());
    }

    @GetMapping("/grupos/{grupoId}/horarios")
    public Map<String, Map<String, Object>> horarios(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String grupoId) {
        return domain.listarHorarios(humanContext(authorization, escuelaId, LEER), grupoId);
    }

    @PutMapping(value = "/grupos/{grupoId}/horarios/{horarioId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guardarHorario(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String grupoId, @PathVariable String horarioId,
            @RequestBody JsonNode request) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_HORARIOS);
        HorarioBody body = body(request, HorarioBody.class, "entrada", "salida");
        domain.guardarHorario(context, grupoId, horarioId, body.entrada(), body.salida());
    }

    @GetMapping("/catalogo")
    public SchoolDomainService.Catalogo catalogo(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId) {
        return domain.catalogo(humanContext(authorization, escuelaId, LEER));
    }

    @GetMapping("/alumnos")
    public Map<String, Map<String, Object>> alumnos(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String grupoId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String q) {
        var context = humanContext(authorization, escuelaId, LEER);
        if ((q != null && q.length() > 100) || (grupoId != null && !grupoId.matches("[A-Za-z0-9_-]{1,128}"))) {
            throw malformed();
        }
        var alumnos = domain.listarAlumnos(context);
        if (grupoId == null && (q == null || q.isBlank())) {
            return alumnos;
        }
        String texto = q == null ? "" : q.strip().toLowerCase(java.util.Locale.ROOT);
        Map<String, Map<String, Object>> resultado = new LinkedHashMap<>();
        alumnos.forEach((id, row) -> {
            String nombre = String.valueOf(row.getOrDefault("nombre", "")).toLowerCase(java.util.Locale.ROOT);
            if ((grupoId == null || grupoId.equals(row.get("idGrupo")))
                    && (id.toLowerCase(java.util.Locale.ROOT).contains(texto) || nombre.contains(texto))) {
                resultado.put(id, row);
            }
        });
        return resultado;
    }

    @PutMapping(value = "/alumnos/{alumnoId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public org.springframework.http.ResponseEntity<SchoolDomainService.AlumnoGuardado> guardarAlumno(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId, @RequestBody JsonNode request,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean confirmacion) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_ALUMNOS);
        AlumnoBody input = body(request, AlumnoBody.class, java.util.Set.of("tutor"), "nombre", "grupoId");
        var tutor = input.tutor() == null || input.tutor().isNull() ? null
                : body(input.tutor(), SchoolDomainService.TutorDatos.class, "nombre", "parentesco", "telefono");
        var resultado = domain.guardarAlumno(context, alumnoId, input.nombre(), input.grupoId(), tutor);
        return confirmacion ? org.springframework.http.ResponseEntity.ok(resultado)
                : org.springframework.http.ResponseEntity.noContent().build();
    }

    public record AlumnoGuardado(String idAlumno, String codigoTutorHash) {}

    @GetMapping("/alumnos/{alumnoId}/edicion")
    public Map<String, Object> alumnoParaEditar(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId) {
        return domain.alumnoParaEditar(humanContext(authorization, escuelaId, GESTIONAR_ALUMNOS), alumnoId);
    }

    @PutMapping(value = "/alumnos/{alumnoId}/edicion", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editarAlumno(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId, @RequestBody JsonNode request) {
        var context = humanContext(authorization, escuelaId, GESTIONAR_ALUMNOS);
        var input = body(request, EditarAlumnoBody.class, java.util.Set.of("tutor"));
        var tutor = input.tutor() == null || input.tutor().isNull() ? null
                : body(input.tutor(), SchoolDomainService.TutorDatos.class);
        domain.editarAlumno(context, alumnoId, new SchoolDomainService.EdicionAlumno(
                input.nombre(), input.grupoId(), input.estado(), tutor));
    }

    @PostMapping("/alumnos/{alumnoId}/codigo-tutor")
    public AlumnoGuardado regenerarCodigoTutor(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId) {
        return new AlumnoGuardado(alumnoId,
                domain.regenerarCodigoTutor(humanContext(authorization, escuelaId, GESTIONAR_ALUMNOS), alumnoId));
    }

    @GetMapping("/alumnos/{alumnoId}/detalle")
    public SchoolDomainService.DetalleAlumno detalleAlumno(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId,
            jakarta.servlet.http.HttpServletResponse response) {
        long start = System.nanoTime();
        var context = humanContext(authorization, escuelaId, LEER);
        long authenticated = System.nanoTime();
        var detalle = domain.detalleAlumno(context, alumnoId);
        long loaded = System.nanoTime();
        var body = new SchoolDomainService.DetalleAlumno(detalle.grupoId(), detalle.tutor(), detalle.codigoAccesoTutor(),
                withIsoDates(detalle.registros()), detalle.horarios());
        response.setHeader("Server-Timing", "session;dur=" + (authenticated - start) / 1_000_000
                + ", firestore;dur=" + (loaded - authenticated) / 1_000_000
                + ", preparation;dur=" + (System.nanoTime() - loaded) / 1_000_000);
        return body;
    }

    @GetMapping("/alumnos/{alumnoId}/registros")
    public Map<String, Map<String, Object>> registros(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId) {
        SchoolContext context = humanContext(authorization, escuelaId, LEER);
        return withIsoDates(domain.listarRegistrosAlumno(context, alumnoId));
    }

    @GetMapping("/alumnos/{alumnoId}/suspensiones")
    public Map<String, Map<String, Object>> suspensiones(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_SUSPENSIONES);
        return withIsoDates(domain.listarSuspensionesAlumno(context, alumnoId));
    }

    @GetMapping("/suspensiones")
    public Map<String, Map<String, Object>> listarSuspensiones(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId) {
        return withIsoDates(domain.listarSuspensiones(humanContext(authorization, escuelaId, GESTIONAR_SUSPENSIONES)));
    }

    @PostMapping(value = "/suspensiones", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void crearSuspension(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @RequestBody JsonNode request) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_SUSPENSIONES);
        SuspensionBody body = body(request, SuspensionBody.class, "id", "alumnoId", "inicio", "motivo");
        domain.guardarSuspension(context, body.id(), body.alumnoId(), body.inicio(), body.fin(), body.motivo(), body.severidad());
    }

    @DeleteMapping("/suspensiones/{suspensionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelarSuspension(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String suspensionId) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_SUSPENSIONES);
        domain.cancelarSuspension(context, suspensionId);
    }

    @PostMapping(value = "/autorizaciones", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void crearAutorizacion(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @RequestBody JsonNode request) {
        SchoolContext context = humanContext(authorization, escuelaId, GESTIONAR_AUTORIZACIONES);
        domain.guardarAutorizacionHoy(context, body(request, Autorizacion.class, "id", "tipo", "motivo"), Instant.now());
    }

    @PostMapping(value = "/asistencia/eventos", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> registrarEvento(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @RequestBody JsonNode request) {
        SchoolContext context = access.authorize(authentication.authenticate(authorization), escuelaId, REGISTRAR_ASISTENCIA);
        if (request == null || !request.isObject()) throw malformed();
        var fields = (com.fasterxml.jackson.databind.node.ObjectNode) request.deepCopy();
        var fingerprintField = fields.remove("fingerprintId");
        Long fingerprint = fingerprintField == null || fingerprintField.isNull()
                ? null : FingerprintId.parse(fingerprintField.asText());
        if (fingerprintField != null && !fingerprintField.isNull() && fingerprint == null) throw malformed();
        EventoAsistencia input = body(fields, EventoAsistencia.class, "eventoId", "instante", "direccion");
        if (fingerprint == null && (input.referenciaLector() == null || input.referenciaLector().isBlank())) throw malformed();
        EventoAsistencia event = new EventoAsistencia(input.eventoId(), input.referenciaLector(), input.registroId(),
                input.instante(), input.direccion(), input.autorizacionId(), fingerprint);
        return Map.of("registroId", domain.registrarAsistencia(context, event));
    }

    @PutMapping(value = "/dispositivos/{dispositivoId}/huellas/{fingerprintId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void asignarHuella(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String dispositivoId, @PathVariable long fingerprintId,
            @RequestBody JsonNode request) {
        var context = humanContext(authorization, escuelaId, SchoolPermission.GESTIONAR_DISPOSITIVOS);
        var input = body(request, LectorBody.class, "alumnoId");
        administration.asignarFingerprint(context, dispositivoId, fingerprintId, input.referenciaLector(), input.alumnoId(), true);
    }

    @PutMapping("/alumnos/{alumnoId}/huella/{fingerprintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void asignarHuellaExistente(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @PathVariable String alumnoId, @PathVariable long fingerprintId) {
        domain.asignarHuellaExistente(humanContext(authorization, escuelaId, GESTIONAR_ALUMNOS), alumnoId, fingerprintId);
    }

    private SchoolContext humanContext(String authorization, String escuelaId, SchoolPermission permission) {
        return access.authorize(authentication.authenticateHuman(authorization), escuelaId, permission);
    }

    private <T> T body(JsonNode request, Class<T> type, String... required) {
        return body(request, type, java.util.Set.of(), required);
    }

    private <T> T body(JsonNode request, Class<T> type, java.util.Set<String> objectFields, String... required) {
        if (request == null || !request.isObject()) {
            throw malformed();
        }
        var fields = request.fields();
        while (fields.hasNext()) {
            var field = fields.next();
            JsonNode value = field.getValue();
            if (!value.isTextual() && !value.isNull()
                    && !(value.isObject() && objectFields.contains(field.getKey()))) {
                throw malformed();
            }
        }
        for (String field : required) {
            JsonNode value = request.path(field);
            if (!value.isTextual() || value.asText().isBlank()) {
                throw malformed();
            }
        }
        try {
            return json.readerFor(type).with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(request);
        } catch (IOException e) {
            throw malformed();
        }
    }

    private static ResponseStatusException malformed() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solicitud inválida.");
    }

    private static Map<String, Map<String, Object>> withIsoDates(Map<String, Map<String, Object>> documents) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        documents.forEach((id, document) -> {
            Map<String, Object> fields = new LinkedHashMap<>();
            document.forEach((key, value) -> fields.put(key, isoDate(value)));
            result.put(id, fields);
        });
        return result;
    }

    private static Object isoDate(Object value) {
        if (value instanceof Timestamp time) {
            return Instant.ofEpochSecond(time.getSeconds(), time.getNanos()).toString();
        }
        if (value instanceof Date time) {
            return time.toInstant().toString();
        }
        return value;
    }

    private record GrupoBody(String nombre) {}
    private record AlumnoBody(String nombre, String grupoId, JsonNode tutor) {}
    private record EditarAlumnoBody(String nombre, String grupoId, String matricula, String iniciales, String estado,
                                   JsonNode tutor) {}
    private record HorarioBody(LocalTime entrada, LocalTime salida) {}
    private record LectorBody(String alumnoId, String referenciaLector) {}
    private record SuspensionBody(String id, String alumnoId, Instant inicio, Instant fin, String motivo, String severidad) {}
}

