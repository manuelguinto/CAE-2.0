package mx.edu.cetis117.asistencia.escuela.intercambio;

import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Instant;
import java.time.LocalTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.ALUMNOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.GRUPOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.REGISTROS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.SUSPENSIONES;

@Service
public class SchoolReports {
    private final SchoolRepository repository;

    public SchoolReports(SchoolRepository repository) {
        this.repository = repository;
    }

    public Map<String, ResumenGrupo> monitorear(SchoolContext scope, LocalDate dia, String grupoId) {
        return calcular(scope, SchoolPermission.MONITOREAR, dia, grupoId);
    }

    public Map<String, ResumenGrupo> exportarResumen(SchoolContext scope, LocalDate dia, String grupoId) {
        return calcular(scope, SchoolPermission.EXPORTAR, dia, grupoId);
    }

    public Detalle monitoreoDetallado(SchoolContext scope, LocalDate dia) {
        scope.require(SchoolPermission.MONITOREAR);
        Objects.requireNonNull(dia);
        return repository.transaction(scope, school -> {
            var groups = school.list(GRUPOS);
            var students = school.list(ALUMNOS);
            var zone = school.zoneId();
            Instant start = dia.atStartOfDay(zone).toInstant();
            Instant end = dia.plusDays(1).atStartOfDay(zone).toInstant();
            Map<String, Map<String, Object>> entries = new java.util.HashMap<>();
            school.list(REGISTROS).values().forEach(row -> {
                if (dia.toString().equals(row.get("fechaEscolar"))
                        && row.get("idAlumno") instanceof String id && instant(row.get("fechaHoraEntrada")) != null) {
                    entries.merge(id, row, (a, b) -> instant(a.get("fechaHoraEntrada"))
                            .isBefore(instant(b.get("fechaHoraEntrada"))) ? a : b);
                }
            });
            List<Suspension> suspensions = new ArrayList<>();
            Set<String> suspended = new HashSet<>();
            school.list(SUSPENSIONES).values().forEach(row -> {
                String id = text(row, "idAlumno");
                var student = students.get(id);
                Instant from = instant(row.get("fechaInicio"));
                Instant until = instant(row.get("fechaFin"));
                if (student != null && Boolean.TRUE.equals(row.get("activo")) && from != null
                        && from.isBefore(end) && (until == null || until.isAfter(start))) {
                    String group = text(student, "idGrupo");
                    if (groups.containsKey(group)) {
                        suspended.add(id);
                        suspensions.add(new Suspension(group, text(groups.get(group), "nombre"), text(student, "nombre"),
                                initials(student), from.atZone(zone).toLocalDate(),
                                until == null ? null : until.atZone(zone).toLocalDate(), text(row, "motivo"),
                                text(row, "severidad")));
                    }
                }
            });
            Map<String, int[]> totals = new TreeMap<>();
            groups.forEach((id, group) -> {
                if (Boolean.TRUE.equals(group.get("activo"))) totals.put(id, new int[3]);
            });
            List<FilaAlumno> absences = new ArrayList<>();
            List<FilaAlumno> delays = new ArrayList<>();
            students.forEach((id, student) -> {
                String group = text(student, "idGrupo");
                var groupData = groups.get(group);
                if (!Boolean.TRUE.equals(student.get("activo")) || groupData == null
                        || !Boolean.TRUE.equals(groupData.get("activo"))) return;
                int[] counts = totals.get(group);
                counts[0]++;
                if (suspended.contains(id)) {
                    counts[1]++;
                    return;
                }
                var row = entries.get(id);
                String groupName = text(groupData, "nombre");
                String name = text(student, "nombre");
                String initials = initials(student);
                if (row == null) {
                    absences.add(new FilaAlumno(group, groupName, name, initials, "Ausente", null, null, null));
                    return;
                }
                counts[2]++;
                if (Boolean.TRUE.equals(row.get("retardo"))) {
                    var arrival = instant(row.get("fechaHoraEntrada")).atZone(zone).toLocalTime();
                    String scheduled = text(row, "horaEntradaProgramada");
                    delays.add(new FilaAlumno(group, groupName, name, initials, "Retardo", scheduled,
                            arrival.withSecond(0).withNano(0).toString(), delayMinutes(scheduled, arrival)));
                }
            });
            var groupRows = totals.entrySet().stream().map(entry -> {
                int[] counts = entry.getValue();
                int eligible = counts[0] - counts[1];
                return new GrupoDetalle(entry.getKey(), text(groups.get(entry.getKey()), "nombre"),
                        counts[0], counts[1], eligible, counts[2], eligible - counts[2],
                        eligible == 0 ? 0 : (int) Math.round(100.0 * counts[2] / eligible));
            }).toList();
            return new Detalle(groupRows, absences, delays, suspensions);
        });
    }

    private static Instant instant(Object value) {
        if (value instanceof com.google.cloud.Timestamp timestamp) {
            return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
        }
        return value instanceof java.util.Date date ? date.toInstant() : null;
    }

    private static String text(Map<String, Object> row, String field) {
        return Objects.toString(row.get(field), "");
    }

    private static String initials(Map<String, Object> student) {
        String stored = text(student, "iniciales");
        if (!stored.isBlank()) return stored;
        return java.util.Arrays.stream(text(student, "nombre").strip().split("\\s+"))
                .filter(word -> !word.isEmpty()).map(word -> word.substring(0, 1))
                .collect(java.util.stream.Collectors.joining()).toUpperCase(java.util.Locale.ROOT);
    }

    private static Long delayMinutes(String scheduled, LocalTime arrival) {
        if (scheduled.isEmpty()) return null;
        try {
            return Math.max(0, Duration.between(LocalTime.parse(scheduled), arrival).toMinutes());
        } catch (java.time.format.DateTimeParseException ex) {
            return null;
        }
    }

    private Map<String, ResumenGrupo> calcular(SchoolContext scope, SchoolPermission permission,
                                               LocalDate dia, String grupoId) {
        scope.require(permission);
        if (dia == null || (grupoId != null && !grupoId.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,47}"))) {
            throw new IllegalArgumentException("Se requiere un día escolar y un filtro válido.");
        }
        return repository.transaction(scope, session -> {
            Map<String, Totales> grupos = new TreeMap<>();
            session.list(GRUPOS).forEach((id, datos) -> {
                if ((grupoId == null || grupoId.equals(id)) && Boolean.TRUE.equals(datos.get("activo"))) {
                    grupos.put(id, new Totales());
                }
            });
            if (grupos.isEmpty()) {
                return Map.of();
            }

            Map<String, Map<String, Object>> alumnos = session.list(ALUMNOS);
            alumnos.values().forEach(alumno -> {
                if (alumno.get("idGrupo") instanceof String id && grupos.containsKey(id)
                        && Boolean.TRUE.equals(alumno.get("activo"))) {
                    grupos.get(id).activos++;
                }
            });
            String fecha = dia.toString();
            session.list(REGISTROS).values().forEach(registro -> {
                if (fecha.equals(registro.get("fechaEscolar")) && registro.get("idGrupo") instanceof String id
                        && grupos.containsKey(id) && registro.get("idAlumno") instanceof String alumno
                        && alumnos.containsKey(alumno) && registro.get("fechaHoraEntrada") != null) {
                    Totales totales = grupos.get(id);
                    totales.presentes.add(alumno);
                    if (Boolean.TRUE.equals(registro.get("retardo"))) {
                        totales.retardos.add(alumno);
                    }
                }
            });
            Map<String, ResumenGrupo> resumen = new TreeMap<>();
            grupos.forEach((id, total) -> resumen.put(id,
                    new ResumenGrupo(total.activos, total.presentes.size(), total.retardos.size())));
            return Collections.unmodifiableMap(resumen);
        });
    }

    public record ResumenGrupo(int alumnosActivosActuales, int alumnosPresentes, int alumnosConRetardo) {}
    public record FilaAlumno(String idGrupo, String grupo, String nombre, String iniciales, String estado,
                            String horaProgramada, String horaEntrada, Long minutosRetardo) {}
    public record Suspension(String idGrupo, String grupo, String nombre, String iniciales, LocalDate fechaInicio,
                             LocalDate fechaFin, String motivo, String severidad) {}
    public record GrupoDetalle(String idGrupo, String grupo, int inscritos, int suspendidos, int elegibles,
                               int registrados, int faltas, int porcentajeAsistencia) {}
    public record Detalle(List<GrupoDetalle> grupos, List<FilaAlumno> faltas, List<FilaAlumno> retardos,
                          List<Suspension> suspensiones) {}

    private static final class Totales {
        int activos;
        final Set<String> presentes = new HashSet<>();
        final Set<String> retardos = new HashSet<>();
    }
}
