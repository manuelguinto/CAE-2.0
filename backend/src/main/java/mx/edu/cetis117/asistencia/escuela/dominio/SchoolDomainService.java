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
            "idAlumno", "idGrupo", "matricula", "nombre", "activo"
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
        require(context, GESTIONAR_ALUMNOS);
        String nombreValidado = text(nombre, "nombre");
        repository.transaction(context, school -> {
            active(school, GRUPOS, grupoId);
            if (!school.hasGroup(grupoId)) {
                throw unavailable();
            }
            Optional<Map<String, Object>> previous = school.get(ALUMNOS, alumnoId);
            if (previous.isPresent() && !school.hasGroup((String) previous.get().get("idGrupo"))) {
                throw unavailable();
            }
            save(school, ALUMNOS, alumnoId, previous, Map.of(
                    "idAlumno", alumnoId,
                    "idGrupo", grupoId,
                    "nombre", nombreValidado
            ));
            return null;
        });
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

    public void guardarSuspension(SchoolContext context, String suspensionId, String alumnoId,
                                  Instant inicio, Instant fin, String motivo) {
        require(context, GESTIONAR_SUSPENSIONES);
        Instant from = Objects.requireNonNull(inicio);
        if (fin != null && !from.isBefore(fin)) {
            throw new IllegalArgumentException("El inicio de la suspensión debe preceder al fin.");
        }
        String reason = text(motivo, "motivo");
        repository.transaction(context, school -> {
            active(school, ALUMNOS, alumnoId);
            Map<String, Object> data = new LinkedHashMap<>(Map.of(
                    "idAlumno", alumnoId, "activo", true, "fechaInicio", Date.from(from),
                    "motivo", reason, "creadoPor", context.actorId()
            ));
            if (fin != null) {
                data.put("fechaFin", Date.from(fin));
            }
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
        require(context, GESTIONAR_AUTORIZACIONES);
        Objects.requireNonNull(authorization);
        if (!Objects.requireNonNull(authorization.inicio()).isBefore(Objects.requireNonNull(authorization.fin()))) {
            throw new IllegalArgumentException("La vigencia de la autorización es inválida.");
        }
        String reason = text(authorization.motivo(), "motivo");
        validateScope(authorization);
        if (authorization.horaEntradaLimite() != null
                && (authorization.tipo() == Ambito.GENERAL || authorization.registroId() != null)) {
            throw new IllegalArgumentException("La autorización de entrada debe referirse a un alumno o grupo.");
        }
        repository.transaction(context, school -> {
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
                            .equals(authorization.inicio().atZone(school.zoneId()).toLocalDate())) {
                    throw unavailable();
                }
            }

            Map<String, Object> values = new LinkedHashMap<>(Map.of(
                    "tipo", authorization.tipo().name(),
                    "direccion", authorization.horaEntradaLimite() == null ? "SALIDA" : "ENTRADA",
                    "inicio", Date.from(authorization.inicio()),
                    "fin", Date.from(authorization.fin()),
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
            school.create(AUTORIZACIONES, authorization.id(), values);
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
                                   Direccion direccion, String autorizacionId) {}
}


