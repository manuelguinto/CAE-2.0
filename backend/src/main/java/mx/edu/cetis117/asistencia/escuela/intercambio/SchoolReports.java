package mx.edu.cetis117.asistencia.escuela.intercambio;

import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.ALUMNOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.GRUPOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.REGISTROS;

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

    private static final class Totales {
        int activos;
        final Set<String> presentes = new HashSet<>();
        final Set<String> retardos = new HashSet<>();
    }
}
