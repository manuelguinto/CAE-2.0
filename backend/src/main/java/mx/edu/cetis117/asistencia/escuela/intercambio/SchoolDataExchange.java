package mx.edu.cetis117.asistencia.escuela.intercambio;

import mx.edu.cetis117.asistencia.escuela.SchoolCollection;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.ALUMNOS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.CLAVES_UNICAS;
import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.GRUPOS;

@Service
public class SchoolDataExchange {
    public static final int MAX_FILAS = 100;
    private final SchoolRepository repository;

    public SchoolDataExchange(SchoolRepository repository) {
        this.repository = repository;
    }

    public int importarAlumnos(SchoolContext scope, List<AlumnoFila> filas) {
        scope.require(SchoolPermission.IMPORTAR);
        var entradas = lote(filas);
        return repository.transaction(scope, session -> {
            List<CambioAlumno> cambios = new ArrayList<>();
            Set<String> alumnos = new HashSet<>();
            Set<String> matriculas = new HashSet<>();
            Map<String, Boolean> gruposValidos = new HashMap<>();

            for (AlumnoFila fila : entradas) {
                validarSeleccion(scope, fila.escuelaId());
                String alumno = identificador(fila.idAlumno());
                String grupo = identificador(fila.idGrupo());
                String matricula = identificador(fila.matricula());
                if (!alumnos.add(alumno) || !matriculas.add(matricula)) {
                    throw new IllegalArgumentException("El lote contiene claves duplicadas.");
                }
                boolean grupoValido = gruposValidos.computeIfAbsent(grupo, key ->
                        session.hasGroup(key) && session.get(GRUPOS, key)
                                .filter(doc -> Boolean.TRUE.equals(doc.get("activo"))).isPresent());
                if (!grupoValido) {
                    throw new IllegalArgumentException("El grupo no está disponible para la fila.");
                }

                Optional<Map<String, Object>> actual = session.get(ALUMNOS, alumno);
                String nuevaClave = claveMatricula(matricula);
                var reserva = session.get(CLAVES_UNICAS, nuevaClave);
                if (reserva.isPresent() && !alumno.equals(reserva.get().get("idAlumno"))) {
                    throw new IllegalArgumentException("La matrícula ya está asignada.");
                }

                String anterior = actual.map(doc -> doc.get("matricula"))
                        .filter(String.class::isInstance).map(String.class::cast).orElse(null);
                String liberar = claveAnterior(session, alumno, anterior, matricula);

                Map<String, Object> datos = new HashMap<>(actual.orElseGet(Map::of));
                datos.put("idAlumno", alumno);
                datos.put("idGrupo", grupo);
                datos.put("nombre", texto(fila.nombre()));
                datos.put("matricula", matricula);
                Long solicitado = mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(fila.fingerprintId());
                if (fila.fingerprintId() != null && !fila.fingerprintId().isBlank() && solicitado == null) {
                    throw new IllegalArgumentException("Identificador de huella fuera de rango.");
                }
                if (datos.get("fingerprintId") == null) {
                    datos.put("fingerprintId", session.reservarFingerprint(alumno, solicitado));
                } else if (solicitado != null
                        && !solicitado.equals(mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(datos.get("fingerprintId")))) {
                    throw new IllegalArgumentException("El identificador de huella ya fue asignado.");
                }
                datos.putIfAbsent("activo", true);
                cambios.add(new CambioAlumno(alumno, datos, actual.isPresent(), nuevaClave,
                        reserva.isPresent(), liberar));
            }

            for (CambioAlumno cambio : cambios) {
                guardar(session, ALUMNOS, cambio.id(), cambio.datos(), cambio.existe());
                if (!cambio.reservaExiste()) {
                    session.create(CLAVES_UNICAS, cambio.reserva(), Map.of("idAlumno", cambio.id()));
                }
                if (cambio.liberar() != null) {
                    session.delete(CLAVES_UNICAS, cambio.liberar());
                }
            }
            return cambios.size();
        });
    }

    public int importarGrupos(SchoolContext scope, List<GrupoFila> filas) {
        scope.require(SchoolPermission.IMPORTAR);
        var entradas = lote(filas);
        return repository.transaction(scope, session -> {
            List<CambioGrupo> cambios = new ArrayList<>();
            Set<String> ids = new HashSet<>();
            for (GrupoFila fila : entradas) {
                validarSeleccion(scope, fila.escuelaId());
                String id = identificador(fila.idGrupo());
                if (!ids.add(id) || !session.hasGroup(id)) {
                    throw new IllegalArgumentException("El grupo no está disponible o está repetido.");
                }
                Optional<Map<String, Object>> actual = session.get(GRUPOS, id);
                Map<String, Object> datos = new HashMap<>(actual.orElseGet(Map::of));
                datos.put("idGrupo", id);
                datos.put("nombre", texto(fila.nombre()));
                datos.putIfAbsent("activo", true);
                cambios.add(new CambioGrupo(id, datos, actual.isPresent()));
            }
            for (CambioGrupo cambio : cambios) {
                guardar(session, GRUPOS, cambio.id(), cambio.datos(), cambio.existe());
            }
            return cambios.size();
        });
    }

    public List<AlumnoExportado> exportarAlumnos(SchoolContext scope, String idGrupo) {
        scope.require(SchoolPermission.EXPORTAR);
        String grupo = idGrupo == null ? null : identificador(idGrupo);
        return repository.transaction(scope, session -> {
            if (grupo != null && (!session.hasGroup(grupo) || session.get(GRUPOS, grupo).isEmpty())) {
                return List.of();
            }
            return session.list(ALUMNOS).entrySet().stream()
                    .filter(doc -> grupo == null || grupo.equals(doc.getValue().get("idGrupo")))
                    .sorted(Map.Entry.comparingByKey())
                    .map(doc -> new AlumnoExportado(doc.getKey(),
                            campo(doc.getValue(), "idGrupo"), campo(doc.getValue(), "nombre"),
                            campo(doc.getValue(), "matricula"), Boolean.TRUE.equals(doc.getValue().get("activo"))))
                    .toList();
        });
    }

    public List<GrupoExportado> exportarGrupos(SchoolContext scope) {
        scope.require(SchoolPermission.EXPORTAR);
        return repository.transaction(scope, session -> session.list(GRUPOS).entrySet().stream()
                .map(doc -> new GrupoExportado(doc.getKey(), campo(doc.getValue(), "nombre"),
                        Boolean.TRUE.equals(doc.getValue().get("activo"))))
                .sorted(Comparator.comparing(GrupoExportado::idGrupo))
                .toList());
    }

    private static String claveAnterior(SchoolRepository.Session session, String alumno,
                                        String anterior, String matricula) {
        if (anterior == null || anterior.equals(matricula)) {
            return null;
        }
        String clave = claveMatricula(anterior);
        return session.get(CLAVES_UNICAS, clave)
                .filter(doc -> alumno.equals(doc.get("idAlumno")))
                .map(doc -> clave).orElse(null);
    }

    private static void guardar(SchoolRepository.Session session, SchoolCollection coleccion,
                                String id, Map<String, Object> datos, boolean existe) {
        if (existe) {
            session.set(coleccion, id, datos);
        } else {
            session.create(coleccion, id, datos);
        }
    }

    private static String claveMatricula(String matricula) {
        return "matricula-" + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(matricula.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static <T> List<T> lote(List<T> filas) {
        if (filas == null || filas.isEmpty() || filas.size() > MAX_FILAS
                || filas.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("El lote debe contener entre 1 y 100 filas válidas.");
        }
        return List.copyOf(filas);
    }

    private static String identificador(String dato) {
        if (dato == null || !dato.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,47}")) {
            throw new IllegalArgumentException("Identificador inválido.");
        }
        return dato;
    }

    private static void validarSeleccion(SchoolContext scope, String escuelaDeclarada) {
        if (escuelaDeclarada != null && !scope.escuelaId().equals(escuelaDeclarada)) {
            throw new IllegalArgumentException("La escuela declarada no corresponde al lote.");
        }
    }

    private static String texto(String dato) {
        if (dato == null || dato.isBlank() || dato.length() > 160) {
            throw new IllegalArgumentException("Nombre inválido.");
        }
        return dato.strip();
    }

    private static String campo(Map<String, Object> doc, String campo) {
        return doc.get(campo) instanceof String valor ? valor : null;
    }

    public record AlumnoFila(String escuelaId, String idAlumno, String idGrupo, String matricula, String nombre,
                             String fingerprintId) {
        public AlumnoFila(String escuelaId, String idAlumno, String idGrupo, String matricula, String nombre) {
            this(escuelaId, idAlumno, idGrupo, matricula, nombre, null);
        }
    }
    public record GrupoFila(String escuelaId, String idGrupo, String nombre) {}
    public record AlumnoExportado(String idAlumno, String idGrupo, String nombre, String matricula, boolean activo) {}
    public record GrupoExportado(String idGrupo, String nombre, boolean activo) {}
    private record CambioGrupo(String id, Map<String, Object> datos, boolean existe) {}
    private record CambioAlumno(String id, Map<String, Object> datos, boolean existe, String reserva,
                                boolean reservaExiste, String liberar) {}
}
