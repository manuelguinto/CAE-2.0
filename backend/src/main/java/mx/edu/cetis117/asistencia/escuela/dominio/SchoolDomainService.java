package mx.edu.cetis117.asistencia.escuela.dominio;

import mx.edu.cetis117.asistencia.escuela.SchoolAccessDeniedException;
import mx.edu.cetis117.asistencia.escuela.SchoolCollection;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.*;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.*;

@Service
public final class SchoolDomainService {

    private static final List<String> CAMPOS_ALUMNO = List.of(
            "idAlumno", "idGrupo", "matricula", "nombre", "activo", "iniciales"
    );
    private static final List<String> CAMPOS_REGISTRO = List.of(
            "idAlumno", "idGrupo", "fechaEscolar", "fechaHoraEntrada", "fechaHoraSalida",
            "estado", "retardo", "horaEntradaProgramada"
    );

    private final SchoolRepository repository;

    public SchoolDomainService(SchoolRepository repository) {
        this.repository = repository;
    }

    public Map<String, Map<String, Object>> listarAlumnos(SchoolContext context) {
        require(context, LEER);
        return repository.transaction(context, school -> project(school.list(ALUMNOS), CAMPOS_ALUMNO));
    }

    public Map<String, Map<String, Object>> listarGrupos(SchoolContext context) {
        require(context, LEER);
        return repository.transaction(context, school -> school.list(GRUPOS));
    }

    public record Catalogo(Map<String, Map<String, Object>> grupos, Map<String, Map<String, Object>> alumnos) {}

    public Catalogo catalogo(SchoolContext context) {
        require(context, LEER);
        return repository.readOnly(context, school ->
                new Catalogo(school.list(GRUPOS), project(school.list(ALUMNOS), CAMPOS_ALUMNO)));
    }

    public List<EstadoSalidaGrupo> estadoSalidaGrupos(SchoolContext context, Instant now) {
        require(context, MONITOREAR);
        return repository.readOnly(context, school -> {
            var date = now.atZone(school.zoneId()).toLocalDate();
            var policy = school.exitPolicy();
            Instant general = null;
            Map<String, Instant> authorized = new java.util.HashMap<>();
            for (var item : school.list(AUTORIZACIONES).values()) {
                if (!Boolean.TRUE.equals(item.get("activo")) || item.get("idRegistro") != null
                        || !"SALIDA".equals(item.getOrDefault("direccion", "SALIDA"))
                        || item.get("inicio") == null || item.get("fin") == null) continue;
                Instant start = SchoolAttendanceService.instant(item.get("inicio"));
                Instant end = SchoolAttendanceService.instant(item.get("fin"));
                if (now.isBefore(start) || !now.isBefore(end)) continue;
                if ("GENERAL".equals(item.get("tipo")) && (general == null || start.isAfter(general))) {
                    general = start;
                } else if ("GRUPO".equals(item.get("tipo")) && item.get("idGrupo") instanceof String id) {
                    authorized.merge(id, start, (a, b) -> a.isAfter(b) ? a : b);
                }
            }
            var grupos = school.list(GRUPOS);
            var horarios = general == null && policy.requiresAuthorization()
                    ? school.horariosSalida(grupos.entrySet().stream()
                        .filter(entry -> Boolean.TRUE.equals(entry.getValue().get("activo"))
                                && !authorized.containsKey(entry.getKey()))
                        .map(Map.Entry::getKey).toList(), date)
                    : Map.<String, Map<String, Object>>of();
            var result = new java.util.ArrayList<EstadoSalidaGrupo>();
            for (var entry : grupos.entrySet()) {
                String id = entry.getKey();
                var group = entry.getValue();
                if (!Boolean.TRUE.equals(group.get("activo"))) continue;
                String status = "PENDIENTE";
                LocalTime effective = null;
                if (general != null) {
                    status = "SALIDA_GENERAL";
                    effective = general.atZone(school.zoneId()).toLocalTime();
                } else if (authorized.containsKey(id)) {
                    status = "SALIDA_POR_AUTORIZACION";
                    effective = authorized.get(id).atZone(school.zoneId()).toLocalTime();
                } else if (!policy.requiresAuthorization()) {
                    status = "SALIDA_HABILITADA";
                } else {
                    var horario = horarios.getOrDefault(id, group);
                    LocalTime scheduled = SchoolAttendanceService.localTime(horario.get("horaSalida"));
                    if (SchoolAttendanceService.exitAllowedBySchedule(school, date, now, scheduled, policy)) {
                        status = "SALIDA_POR_HORARIO";
                        effective = scheduled;
                    }
                }
                result.add(new EstadoSalidaGrupo(id, Objects.toString(group.get("nombre"), id), status,
                        !"PENDIENTE".equals(status), effective == null ? null : effective.withSecond(0).withNano(0).toString()));
            }
            result.sort(java.util.Comparator.comparing(EstadoSalidaGrupo::nombre, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(EstadoSalidaGrupo::idGrupo));
            return List.copyOf(result);
        });
    }

    public record EstadoSalidaGrupo(String idGrupo, String nombre, String estadoSalida,
                                   boolean salidaHabilitada, String horaSalidaEfectiva) {}

    public Map<String, Map<String, Object>> listarHorarios(SchoolContext context, String grupoId) {
        require(context, LEER);
        return repository.transaction(context, school -> {
            active(school, GRUPOS, grupoId);
            return school.listHorarios(grupoId);
        });
    }

    public Map<String, Map<String, Object>> listarRegistrosAlumno(SchoolContext context, String alumnoId) {
        require(context, LEER);
        return repository.transaction(context, school -> {
            active(school, ALUMNOS, alumnoId);
            return project(school.findByStudent(REGISTROS, alumnoId), CAMPOS_REGISTRO);
        });
    }

    public record DetalleAlumno(String grupoId, Map<String, String> tutor, String codigoAccesoTutor,
            Map<String, Map<String, Object>> registros, Map<String, Map<String, Object>> horarios) {}

    public DetalleAlumno detalleAlumno(SchoolContext context, String alumnoId) {
        require(context, LEER);
        return repository.readOnly(context, school -> {
            if (!school.hasSchoolWideScope()) {
                throw new SchoolAccessDeniedException();
            }
            var alumno = existing(school, ALUMNOS, alumnoId);
            var tutor = new LinkedHashMap<String, String>();
            if (alumno.get("tutor") instanceof Map<?, ?> datos) {
                for (String campo : List.of("nombre", "parentesco", "telefono", "telefonoAlternativo", "correo")) {
                    if (datos.get(campo) instanceof String valor && !valor.isBlank()) {
                        tutor.put(campo, valor);
                    }
                }
            }
            String grupoId = alumno.get("idGrupo") instanceof String id && !id.isBlank() ? id : null;
            var horarios = grupoId != null && school.get(GRUPOS, grupoId)
                    .filter(grupo -> Boolean.TRUE.equals(grupo.get("activo"))).isPresent()
                    ? school.listHorarios(grupoId) : Map.<String, Map<String, Object>>of();
            var registros = new LinkedHashMap<>(project(school.findByStudent(REGISTROS, alumnoId), CAMPOS_REGISTRO));
            school.eventosBitacora(alumnoId, grupoId)
                    .forEach((id, event) -> registros.put(id, event.fields()));
            // The historical field contains the issued six-digit tutor code, despite its name.
            String codigo = alumno.get("codigoTutorHash") instanceof String valor && valor.matches("[0-9]{6}")
                    ? valor : null;
            return new DetalleAlumno(grupoId, tutor, codigo, registros, horarios);
        });
    }

    public Map<String, Map<String, Object>> listarSuspensionesAlumno(SchoolContext context, String alumnoId) {
        require(context, GESTIONAR_SUSPENSIONES);
        return repository.transaction(context, school -> {
            active(school, ALUMNOS, alumnoId);
            return school.findByStudent(SUSPENSIONES, alumnoId);
        });
    }

    public Map<String, Map<String, Object>> listarSalidasPendientes(SchoolContext context, LocalDate fecha) {
        require(context, LEER);
        String date = Objects.requireNonNull(fecha).toString();
        return repository.transaction(context, school -> {
            Map<String, Map<String, Object>> result = new LinkedHashMap<>();
            school.list(REGISTROS).forEach((id, record) -> {
                if (date.equals(record.get("fechaEscolar")) && "ENTRADA_REGISTRADA".equals(record.get("estado"))) {
                    result.put(id, record);
                }
            });
            return project(result, CAMPOS_REGISTRO);
        });
    }

    public void guardarGrupo(SchoolContext context, String grupoId, String nombre) {
        require(context, GESTIONAR_GRUPOS);
        String nombreValidado = text(nombre, "nombre");
        repository.transaction(context, school -> {
            if (!school.hasGroup(grupoId)) {
                throw unavailable();
            }
            save(school, GRUPOS, grupoId, school.get(GRUPOS, grupoId),
                    Map.of("idGrupo", grupoId, "nombre", nombreValidado));
            return null;
        });
    }

    public void guardarAlumno(SchoolContext context, String alumnoId, String nombre, String grupoId) {
        guardarAlumno(context, alumnoId, nombre, grupoId, null);
    }

    public AlumnoGuardado guardarAlumno(SchoolContext context, String alumnoId, String nombre, String grupoId, TutorDatos tutor) {
        require(context, GESTIONAR_ALUMNOS);
        String nombreValidado = text(nombre, "nombre");
        var fields = new LinkedHashMap<String, Object>(Map.of(
                "idAlumno", alumnoId, "idGrupo", grupoId, "nombre", nombreValidado));
        if (tutor != null) fields.put("tutor", tutor.fields());
        return repository.transaction(context, school -> {
            active(school, GRUPOS, grupoId);
            if (!school.hasGroup(grupoId)) {
                throw unavailable();
            }
            Optional<Map<String, Object>> previous = school.get(ALUMNOS, alumnoId);
            if (previous.isPresent() && !school.hasGroup((String) previous.get().get("idGrupo"))) {
                throw unavailable();
            }
            var datosAlumno = new LinkedHashMap<>(fields);
            Object fingerprint = previous.map(alumno -> alumno.get("fingerprintId")).orElse(null);
            if (fingerprint == null) {
                fingerprint = school.reservarFingerprint(alumnoId, null);
                datosAlumno.put("fingerprintId", fingerprint);
            }
            Object codigoAnterior = previous.map(alumno -> alumno.get("codigoTutorHash")).orElse(null);
            if (tutor != null && !(codigoAnterior instanceof String codigo && !codigo.isBlank())) {
                datosAlumno.put("codigoTutorHash", school.emitirCodigoTutor(alumnoId));
            }
            save(school, ALUMNOS, alumnoId, previous, datosAlumno);
            Object codigoGuardado = datosAlumno.getOrDefault("codigoTutorHash", codigoAnterior);
            return new AlumnoGuardado(alumnoId,
                    codigoGuardado instanceof String codigo && codigo.matches("[0-9]{6}") ? codigo : null,
                    mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(fingerprint));
        });
    }

    public record AlumnoGuardado(String idAlumno, String codigoTutorHash, Long fingerprintId) {}

    public record TutorDatos(String nombre, String parentesco, String telefono,
                             String telefonoAlternativo, String correo) {
        private Map<String, String> fields() {
            text(nombre, "el nombre del tutor");
            text(parentesco, "el parentesco");
            text(telefono, "el teléfono");
            return editableFields();
        }

        private Map<String, String> editableFields() {
            return Map.of(
                    "nombre", tutorText(nombre, 120),
                    "parentesco", tutorText(parentesco, 80),
                    "telefono", tutorText(telefono, 40),
                    "telefonoAlternativo", tutorText(telefonoAlternativo, 40),
                    "correo", tutorText(correo, 254));
        }
        private static String tutorText(String value, int maxLength) {
            String normalized = value == null ? "" : value.strip();
            if (normalized.length() > maxLength) throw new IllegalArgumentException("Un dato del tutor supera la longitud permitida.");
            return normalized;
        }
    }

    public record EdicionAlumno(String nombre, String grupoId, String estado, TutorDatos tutor) {}

    public Map<String, Object> alumnoParaEditar(SchoolContext context, String alumnoId) {
        require(context, GESTIONAR_ALUMNOS);
        return repository.readOnly(context, school -> {
            var alumno = alumnoEditable(school, alumnoId);
            var campos = new LinkedHashMap<String, Object>();
            for (String campo : List.of("nombre", "idGrupo", "codigoTutorHash")) {
                if (alumno.get(campo) instanceof String valor
                        && (!"codigoTutorHash".equals(campo) || valor.matches("[0-9]{1,6}"))) {
                    campos.put(campo, valor);
                }
            }
            if (alumno.get("activo") instanceof Boolean activo) campos.put("activo", activo);
            Long fingerprint = mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(alumno.get("fingerprintId"));
            if (fingerprint != null) campos.put("fingerprintId", fingerprint);
            if (alumno.get("tutor") instanceof Map<?, ?> tutor) {
                var contacto = new LinkedHashMap<String, String>();
                for (String campo : List.of("nombre", "parentesco", "telefono", "telefonoAlternativo", "correo")) {
                    if (tutor.get(campo) instanceof String valor) contacto.put(campo, valor);
                }
                campos.put("tutor", contacto);
            }
            return campos;
        });
    }

    public void editarAlumno(SchoolContext context, String alumnoId, EdicionAlumno cambios) {
        require(context, GESTIONAR_ALUMNOS);
        String nombre = TutorDatos.tutorText(cambios.nombre(), 200);
        String grupo = Objects.toString(cambios.grupoId(), "").strip();
        String estado = Objects.toString(cambios.estado(), "").strip();
        if (!estado.isEmpty() && !List.of("ACTIVO", "INACTIVO").contains(estado)) {
            throw new IllegalArgumentException("Estado inválido.");
        }
        repository.transaction(context, school -> {
            var alumno = alumnoEditable(school, alumnoId);
            var datos = new LinkedHashMap<>(alumno);
            if (!nombre.isEmpty()) datos.put("nombre", nombre);
            if (!grupo.isEmpty() && !grupo.equals(alumno.get("idGrupo"))) {
                active(school, GRUPOS, grupo);
                datos.put("idGrupo", grupo);
            }
            if (!estado.isEmpty()) datos.put("activo", "ACTIVO".equals(estado));
            if (cambios.tutor() != null) {
                var contacto = new LinkedHashMap<String, Object>();
                if (alumno.get("tutor") instanceof Map<?, ?> previo) {
                    previo.forEach((key, value) -> {
                        if (key instanceof String campo) contacto.put(campo, value);
                    });
                }
                cambios.tutor().editableFields().forEach((campo, valor) -> {
                    if (!valor.isEmpty()) contacto.put(campo, valor);
                });
                if (!contacto.isEmpty()) datos.put("tutor", contacto);
            }
            if (!datos.equals(alumno)) school.set(ALUMNOS, alumnoId, datos);
            return null;
        });
    }

    public String regenerarCodigoTutor(SchoolContext context, String alumnoId) {
        require(context, GESTIONAR_ALUMNOS);
        return repository.transaction(context, school -> {
            var alumno = alumnoEditable(school, alumnoId);
            String codigo = school.emitirCodigoTutor(alumnoId,
                    alumno.get("codigoTutorHash") instanceof String anterior ? anterior : null);
            var datos = new LinkedHashMap<>(alumno);
            datos.put("codigoTutorHash", codigo);
            school.set(ALUMNOS, alumnoId, datos);
            return codigo;
        });
    }

    public void asignarHuellaExistente(SchoolContext context, String alumnoId, long fingerprintId) {
        require(context, GESTIONAR_ALUMNOS);
        if (mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(fingerprintId) == null) {
            throw new IllegalArgumentException("Identificador de huella fuera de rango.");
        }
        repository.transaction(context, school -> {
            var alumno = alumnoEditable(school, alumnoId);
            Object previo = alumno.get("fingerprintId");
            if (previo != null) {
                if (Long.valueOf(fingerprintId).equals(mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(previo))) return null;
                throw new SchoolEventConflictException();
            }
            var datos = new LinkedHashMap<>(alumno);
            datos.put("fingerprintId", school.reservarFingerprint(alumnoId, fingerprintId));
            school.set(ALUMNOS, alumnoId, datos);
            return null;
        });
    }

    private static Map<String, Object> alumnoEditable(SchoolRepository.Session school, String alumnoId) {
        if (!school.hasSchoolWideScope()) throw new SchoolAccessDeniedException();
        return existing(school, ALUMNOS, alumnoId);
    }

    public void guardarHorario(SchoolContext context, String grupoId, String horarioId,
                               LocalTime entrada, LocalTime salida) {
        require(context, GESTIONAR_HORARIOS);
        if (!Objects.requireNonNull(entrada).isBefore(Objects.requireNonNull(salida))) {
            throw new IllegalArgumentException("La entrada del horario debe preceder a la salida.");
        }
        repository.transaction(context, school -> {
            active(school, GRUPOS, grupoId);
            school.setHorario(grupoId, horarioId, Map.of(
                    "idGrupo", grupoId,
                    "horaEntrada", entrada.toString(),
                    "horaSalida", salida.toString()
            ));
            return null;
        });
    }

    public Map<String, Map<String, Object>> listarSuspensiones(SchoolContext context) {
        require(context, GESTIONAR_SUSPENSIONES);
        return repository.transaction(context, school -> school.list(SUSPENSIONES));
    }

    public void guardarSuspension(SchoolContext context, String suspensionId, String alumnoId,
                                  Instant inicio, Instant fin, String motivo) {
        guardarSuspension(context, suspensionId, alumnoId, inicio, fin, motivo, null);
    }

    public void guardarSuspension(SchoolContext context, String suspensionId, String alumnoId,
                                  Instant inicio, Instant fin, String motivo, String severidad) {
        require(context, GESTIONAR_SUSPENSIONES);
        Instant from = Objects.requireNonNull(inicio);
        if (fin != null && !from.isBefore(fin)) {
            throw new IllegalArgumentException("El inicio de la suspensión debe preceder al fin.");
        }
        String reason = text(motivo, "motivo");
        if (severidad != null && !java.util.Set.of("DISCIPLINARIA", "ACUMULADA", "CRÍTICA").contains(severidad)) {
            throw new IllegalArgumentException("La severidad no es válida.");
        }
        repository.transaction(context, school -> {
            active(school, ALUMNOS, alumnoId);
            Map<String, Object> data = new LinkedHashMap<>(Map.of(
                    "idAlumno", alumnoId, "activo", true, "fechaInicio", Date.from(from),
                    "motivo", reason, "creadoPor", context.actorId()
            ));
            if (fin != null) {
                data.put("fechaFin", Date.from(fin));
            }
            if (severidad != null) data.put("severidad", severidad);
            school.create(SUSPENSIONES, suspensionId, data);
            return null;
        });
    }

    public void cancelarSuspension(SchoolContext context, String suspensionId) {
        require(context, GESTIONAR_SUSPENSIONES);
        repository.transaction(context, school -> {
            Map<String, Object> suspension = new LinkedHashMap<>(existing(school, SUSPENSIONES, suspensionId));
            active(school, ALUMNOS, (String) suspension.get("idAlumno"));
            suspension.put("activo", false);
            suspension.put("canceladoPor", context.actorId());
            school.set(SUSPENSIONES, suspensionId, suspension);
            return null;
        });
    }

    public void guardarAutorizacion(SchoolContext context, Autorizacion authorization) {
        guardarAutorizacion(context, authorization, null);
    }

    public void guardarAutorizacionHoy(SchoolContext context, Autorizacion authorization, Instant now) {
        guardarAutorizacion(context, authorization, Objects.requireNonNull(now));
    }

    private void guardarAutorizacion(SchoolContext context, Autorizacion authorization, Instant now) {
        require(context, GESTIONAR_AUTORIZACIONES);
        Objects.requireNonNull(authorization);
        if (now == null && !Objects.requireNonNull(authorization.inicio()).isBefore(Objects.requireNonNull(authorization.fin()))) {
            throw new IllegalArgumentException("La vigencia de la autorización es inválida.");
        }
        String reason = text(authorization.motivo(), "motivo");
        validateScope(authorization);
        if (authorization.horaEntradaLimite() != null
                && (authorization.tipo() == Ambito.GENERAL || authorization.registroId() != null)) {
            throw new IllegalArgumentException("La autorización de entrada debe referirse a un alumno o grupo.");
        }
        repository.transaction(context, school -> {
            var inicio = now == null ? authorization.inicio() : now;
            var dia = inicio.atZone(school.zoneId()).toLocalDate();
            var fin = now == null ? authorization.fin() : dia.plusDays(1).atStartOfDay(school.zoneId()).toInstant();
            String alumno = authorization.alumnoId();
            String grupo = authorization.grupoId();
            if (alumno != null) {
                grupo = (String) active(school, ALUMNOS, alumno).get("idGrupo");
            }
            if (grupo != null) {
                active(school, GRUPOS, grupo);
            } else if (!school.hasSchoolWideScope()) {
                throw unavailable();
            }

            if (authorization.registroId() != null) {
                Map<String, Object> registro = existing(school, REGISTROS, authorization.registroId());
                if (!alumno.equals(registro.get("idAlumno")) || !grupo.equals(registro.get("idGrupo"))
                        || !"ENTRADA_REGISTRADA".equals(registro.get("estado"))
                        || !SchoolAttendanceService.instant(registro.get("fechaHoraEntrada"))
                            .atZone(school.zoneId()).toLocalDate()
                            .equals(dia)) {
                    throw unavailable();
                }
            }

            Map<String, Object> values = new LinkedHashMap<>(Map.of(
                    "tipo", authorization.tipo().name(),
                    "direccion", authorization.horaEntradaLimite() == null ? "SALIDA" : "ENTRADA",
                    "inicio", Date.from(inicio),
                    "fin", Date.from(fin),
                    "motivo", reason, "actorId", context.actorId(), "activo", true
            ));
            if (alumno != null) {
                values.put("idAlumno", alumno);
            }
            if (grupo != null) {
                values.put("idGrupo", grupo);
            }
            if (authorization.registroId() != null) {
                values.put("idRegistro", authorization.registroId());
            }
            if (authorization.horaEntradaLimite() != null) {
                values.put("horaEntradaLimite", authorization.horaEntradaLimite().toString());
            }
            String id = now != null && authorization.tipo() == Ambito.GENERAL
                    ? "salida-general-" + dia : authorization.id();
            school.create(AUTORIZACIONES, id, values);
            return null;
        });
    }

    public String registrarAsistencia(SchoolContext context, EventoAsistencia event) {
        return SchoolAttendanceService.registrar(repository, context, event);
    }

    private static void validateScope(Autorizacion value) {
        boolean valid = switch (Objects.requireNonNull(value.tipo())) {
            case ALUMNO -> value.alumnoId() != null && value.grupoId() == null;
            case GRUPO -> value.alumnoId() == null && value.grupoId() != null && value.registroId() == null;
            case GENERAL -> value.alumnoId() == null && value.grupoId() == null && value.registroId() == null;
        };
        if (!valid) {
            throw new IllegalArgumentException("El ámbito de la autorización es inconsistente.");
        }
    }

    private static Map<String, Map<String, Object>> project(Map<String, Map<String, Object>> source,
                                                           List<String> fields) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        source.forEach((id, document) -> {
            Map<String, Object> values = new LinkedHashMap<>();
            for (String field : fields) {
                Object value = document.get(field);
                if (value != null) {
                    values.put(field, value);
                }
            }
            result.put(id, Map.copyOf(values));
        });
        return Map.copyOf(result);
    }

    private static void save(SchoolRepository.Session school, SchoolCollection collection, String id,
                             Optional<Map<String, Object>> previous, Map<String, Object> fields) {
        Map<String, Object> document = new LinkedHashMap<>(previous.orElse(Map.of("activo", true)));
        document.putAll(fields);
        if (previous.isPresent()) {
            school.set(collection, id, document);
        } else {
            school.create(collection, id, document);
        }
    }

    static Map<String, Object> active(SchoolRepository.Session school, SchoolCollection collection, String id) {
        Map<String, Object> document = existing(school, collection, id);
        if (!Boolean.TRUE.equals(document.get("activo"))) {
            throw unavailable();
        }
        return document;
    }

    static Map<String, Object> existing(SchoolRepository.Session school, SchoolCollection collection, String id) {
        return school.get(collection, id).orElseThrow(SchoolDomainService::unavailable);
    }

    static SchoolResourceUnavailableException unavailable() {
        return new SchoolResourceUnavailableException();
    }

    static void require(SchoolContext context, SchoolPermission permission) {
        if (context == null || context.permission() != permission) {
            throw new SchoolAccessDeniedException();
        }
    }

    private static String text(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Se requiere " + field + ".");
        }
        return value.strip();
    }

    public enum Ambito { ALUMNO, GRUPO, GENERAL }

    public enum Direccion { ENTRADA, SALIDA }

    public record Autorizacion(String id, Ambito tipo, String alumnoId, String grupoId, String registroId,
                               Instant inicio, Instant fin, String motivo, LocalTime horaEntradaLimite) {
        public Autorizacion(String id, Ambito tipo, String alumnoId, String grupoId, String registroId,
                            Instant inicio, Instant fin, String motivo) {
            this(id, tipo, alumnoId, grupoId, registroId, inicio, fin, motivo, null);
        }
    }

    public record EventoAsistencia(String eventoId, String referenciaLector, String registroId, Instant instante,
                                   Direccion direccion, String autorizacionId, Long fingerprintId) {
        public EventoAsistencia(String eventoId, String referenciaLector, String registroId, Instant instante,
                                Direccion direccion, String autorizacionId) {
            this(eventoId, referenciaLector, registroId, instante, direccion, autorizacionId, null);
        }
    }
}


