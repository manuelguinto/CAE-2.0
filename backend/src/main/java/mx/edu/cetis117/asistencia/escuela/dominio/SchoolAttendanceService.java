package mx.edu.cetis117.asistencia.escuela.dominio;

import com.google.cloud.Timestamp;
import mx.edu.cetis117.asistencia.escuela.FingerprintId;
import mx.edu.cetis117.asistencia.escuela.SchoolAccessDeniedException;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPrincipal;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.EventoAsistencia;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.*;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.REGISTRAR_ASISTENCIA;
import static mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.*;
import static mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService.Direccion.ENTRADA;

final class SchoolAttendanceService {

    private static final Pattern EVENT_SEGMENT = Pattern.compile("[A-Za-z0-9_-]{1,128}");

    private SchoolAttendanceService() {}

    static String registrar(SchoolRepository repository, SchoolContext context, EventoAsistencia event) {
        require(context, REGISTRAR_ASISTENCIA);
        Objects.requireNonNull(event);
        String eventId = segment(event.eventoId());
        Long fingerprint = event.fingerprintId();
        if (fingerprint != null && FingerprintId.parse(fingerprint) == null) {
            throw new IllegalArgumentException("Identificador de huella fuera de rango.");
        }
        String reader = segment(Objects.toString(event.referenciaLector(), Objects.toString(fingerprint, null)));
        Instant at = Instant.ofEpochMilli(Objects.requireNonNull(event.instante()).toEpochMilli());
        boolean entry = Objects.requireNonNull(event.direccion()) == ENTRADA;

        return repository.transaction(context, school -> {
            if (school.actorKind() != SchoolPrincipal.Kind.DISPOSITIVO) {
                throw new SchoolAccessDeniedException();
            }
            String device = context.actorId();
            String dedupId = device + ":" + eventId;
            Map<String, Object> received = eventFields(event, at, reader);
            var duplicate = school.get(DEDUPLICACION, dedupId);
            if (duplicate.isPresent()) {
                Map<String, Object> previous = duplicate.get();
                for (var field : received.entrySet()) {
                    if (!field.getValue().equals(previous.get(field.getKey()))) {
                        throw new SchoolEventConflictException();
                    }
                }
                return (String) previous.get("idRegistro");
            }

            Map<String, Object> assignment = active(school, ASIGNACIONES_LECTOR, device + ":" + reader);
            if (!device.equals(assignment.get("idDispositivo"))) {
                throw unavailable();
            }
            String alumnoId = (String) assignment.get("idAlumno");
            Map<String, Object> student = active(school, ALUMNOS, alumnoId);
            Long configuredFingerprint = FingerprintId.parse(student.get("fingerprintId"));
            if (fingerprint != null && !fingerprint.equals(configuredFingerprint)) throw unavailable();
            String grupoId = (String) student.get("idGrupo");
            active(school, GRUPOS, grupoId);
            if (isSuspended(school, alumnoId, at)) {
                throw new IllegalArgumentException("El alumno tiene una suspensión vigente.");
            }

            LocalDate date = at.atZone(school.zoneId()).toLocalDate();
            String registroId = UUID.nameUUIDFromBytes((alumnoId + ":" + date).getBytes(StandardCharsets.UTF_8)).toString();
            if (event.registroId() != null && !registroId.equals(event.registroId())) {
                throw unavailable();
            }

            var previous = school.get(REGISTROS, registroId);
            Map<String, Object> record;
            if (entry) {
                if (previous.isPresent()) {
                    throw new IllegalArgumentException("Ya existe una entrada para el alumno en el día escolar.");
                }
                record = new LinkedHashMap<>(Map.of(
                        "idAlumno", alumnoId,
                        "idGrupo", grupoId,
                        "idDispositivo", device,
                        "fechaHoraEntrada", Date.from(at),
                        "fechaEscolar", date.toString(),
                        "estado", "ENTRADA_REGISTRADA"
                ));
                LocalTime start = horario(school, grupoId, date, "horaEntrada");
                if (event.autorizacionId() != null) {
                    Map<String, Object> authorization = verifyAuthorization(school, event.autorizacionId(),
                            alumnoId, grupoId, registroId, at, "ENTRADA");
                    start = localTime(authorization.get("horaEntradaLimite"));
                    if (start == null) {
                        throw unavailable();
                    }
                    record.put("idAutorizacionEntrada", event.autorizacionId());
                }
                if (start != null) {
                    record.put("retardo", at.atZone(school.zoneId()).toLocalTime().isAfter(start));
                    record.put("horaEntradaProgramada", start.toString());
                }
            } else {
                record = new LinkedHashMap<>(previous.orElseThrow(SchoolDomainService::unavailable));
                if (!alumnoId.equals(record.get("idAlumno")) || !date.toString().equals(record.get("fechaEscolar"))
                        || !"ENTRADA_REGISTRADA".equals(record.get("estado"))
                        || at.isBefore(instant(record.get("fechaHoraEntrada")))) {
                    throw unavailable();
                }
                if (event.autorizacionId() != null) {
                    verifyAuthorization(school, event.autorizacionId(), alumnoId,
                            (String) record.get("idGrupo"), registroId, at, "SALIDA");
                    record.put("idAutorizacion", event.autorizacionId());
                } else if (requiresExitAuthorization(school, (String) record.get("idGrupo"), date, at)) {
                    throw new IllegalArgumentException("La salida requiere una autorización vigente.");
                }
                record.put("fechaHoraSalida", Date.from(at));
                record.put("idDispositivoSalida", device);
                record.put("estado", "SALIDA_REGISTRADA");
            }

            if (configuredFingerprint != null) record.put("fingerprintId", configuredFingerprint);
            // Las lecturas de autorización y referencias terminan antes de encolar escrituras.
            if (entry) {
                school.create(REGISTROS, registroId, record);
            } else {
                school.set(REGISTROS, registroId, record);
            }
            received.put("idRegistro", registroId);
            received.put("idDispositivo", device);
            school.create(DEDUPLICACION, dedupId, received);
            return registroId;
        });
    }

    private static boolean isSuspended(SchoolRepository.Session school, String alumnoId, Instant at) {
        return school.findByStudent(SUSPENSIONES, alumnoId).values().stream()
                .filter(suspension -> alumnoId.equals(suspension.get("idAlumno")))
                .filter(suspension -> Boolean.TRUE.equals(suspension.get("activo")))
                .anyMatch(suspension -> !at.isBefore(instant(suspension.get("fechaInicio")))
                        && (suspension.get("fechaFin") == null || at.isBefore(instant(suspension.get("fechaFin")))));
    }

    private static Map<String, Object> verifyAuthorization(SchoolRepository.Session school, String id,
            String alumnoId, String grupoId, String registroId, Instant at, String direction) {
        Map<String, Object> authorization = active(school, AUTORIZACIONES, id);
        Object type = authorization.get("tipo");
        boolean matches = "GENERAL".equals(type)
                || ("GRUPO".equals(type) && grupoId.equals(authorization.get("idGrupo")))
                || ("ALUMNO".equals(type) && alumnoId.equals(authorization.get("idAlumno"))
                        && grupoId.equals(authorization.get("idGrupo")));
        if (!matches || !direction.equals(authorization.getOrDefault("direccion", "SALIDA"))
                || (authorization.containsKey("idRegistro") && !registroId.equals(authorization.get("idRegistro")))
                || at.isBefore(instant(authorization.get("inicio"))) || !at.isBefore(instant(authorization.get("fin")))) {
            throw unavailable();
        }
        return authorization;
    }

    private static boolean requiresExitAuthorization(SchoolRepository.Session school, String grupoId,
                                                      LocalDate date, Instant at) {
        var policy = school.exitPolicy();
        if (!policy.requiresAuthorization()) return false;
        LocalTime scheduled = horario(school, grupoId, date, "horaSalida");
        return !exitAllowedBySchedule(school, date, at, scheduled, policy);
    }

    static boolean exitAllowedBySchedule(SchoolRepository.Session school, LocalDate date, Instant at,
                                         LocalTime scheduled, SchoolRepository.ExitPolicy policy) {
        return scheduled != null && !at.isBefore(date.atTime(scheduled).atZone(school.zoneId())
                .toInstant().minusSeconds(policy.toleranceMinutes() * 60));
    }

    static LocalTime horario(SchoolRepository.Session school, String grupoId,
                                      LocalDate date, String campo) {
        var schedule = school.getHorario(grupoId, date.toString())
                .or(() -> school.getHorario(grupoId, date.getDayOfWeek().name().toLowerCase(Locale.ROOT)))
                .or(() -> school.getHorario(grupoId, "base"));
        if (schedule.isPresent()) {
            return localTime(schedule.get().get(campo));
        }
        return localTime(existing(school, GRUPOS, grupoId).get(campo.equals("horaEntrada") ? "horarioEntrada" : campo));
    }

    static LocalTime localTime(Object value) {
        return value instanceof String text && !text.isBlank() ? LocalTime.parse(text) : null;
    }

    private static Map<String, Object> eventFields(EventoAsistencia event, Instant at, String reader) {
        var fields = new LinkedHashMap<String, Object>(Map.of(
                "claveLector", reader,
                "direccion", event.direccion().name(),
                "instanteMs", at.toEpochMilli(),
                "registroSolicitado", Objects.requireNonNullElse(event.registroId(), ""),
                "autorizacionSolicitada", Objects.requireNonNullElse(event.autorizacionId(), "")
        ));
        if (event.fingerprintId() != null) fields.put("fingerprintId", event.fingerprintId());
        return fields;
    }

    static Instant instant(Object value) {
        if (value instanceof Timestamp time) {
            return Instant.ofEpochSecond(time.getSeconds(), time.getNanos());
        }
        if (value instanceof Date time) {
            return time.toInstant();
        }
        throw unavailable();
    }

    private static String segment(String value) {
        if (value == null || !EVENT_SEGMENT.matcher(value).matches()) {
            throw new IllegalArgumentException("Identificador de evento o lector inválido.");
        }
        return value;
    }
}


