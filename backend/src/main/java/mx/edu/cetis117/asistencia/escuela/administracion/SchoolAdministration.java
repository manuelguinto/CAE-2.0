package mx.edu.cetis117.asistencia.escuela.administracion;

import mx.edu.cetis117.asistencia.escuela.SchoolAccessDeniedException;
import mx.edu.cetis117.asistencia.escuela.SchoolCollection;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.SchoolRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static mx.edu.cetis117.asistencia.escuela.SchoolCollection.*;
import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.*;

@Service
public class SchoolAdministration {
    private final SchoolRepository repository;

    public SchoolAdministration(SchoolRepository repository) {
        this.repository = repository;
    }

    public Map<String, Map<String, Object>> listarMembresias(SchoolContext scope) {
        scope.require(GESTIONAR_MEMBRESIAS);
        return repository.transaction(scope, session -> session.list(MEMBRESIAS));
    }

    public void guardarMembresia(SchoolContext scope, String uid, Membresia detalle) {
        scope.require(GESTIONAR_MEMBRESIAS);
        Objects.requireNonNull(detalle);
        if (scope.actorId().equals(uid)) {
            throw new SchoolAccessDeniedException();
        }
        validarPermisos(detalle);
        repository.transaction(scope, session -> {
            verificarScopeTotal(session);
            var anterior = session.get(MEMBRESIAS, uid);
            if (anterior.filter(member -> "SUPERUSUARIO".equals(member.get("rol"))).isPresent()) {
                throw new SchoolAccessDeniedException();
            }
            if (anterior.isPresent() && administradorActivo(anterior.get())
                    && (!detalle.activo() || detalle.rol() != Rol.ADMINISTRADOR)) {
                boolean otro = session.list(MEMBRESIAS).entrySet().stream()
                        .anyMatch(entry -> !uid.equals(entry.getKey()) && administradorActivo(entry.getValue()));
                if (!otro) {
                    throw new IllegalArgumentException("Debe permanecer un administrador activo.");
                }
            }
            for (String grupo : detalle.grupos()) {
                if (session.get(GRUPOS, grupo).filter(doc -> Boolean.TRUE.equals(doc.get("activo"))).isEmpty()) {
                    throw new IllegalArgumentException("El grupo no está disponible.");
                }
            }
            long version = anterior.map(doc -> siguienteVersion(doc, "version")).orElse(1L);
            guardar(session, MEMBRESIAS, uid, Map.of(
                    "uid", uid, "rol", detalle.rol().name(), "activo", detalle.activo(),
                    "permisos", detalle.permisos().stream().map(Enum::name).sorted().toList(),
                    "gruposAsignados", detalle.grupos().stream().sorted().toList(), "version", version
            ), anterior.isPresent());
            session.synchronizeMembershipIndex(uid);
            return null;
        });
    }

    public long guardarDispositivo(SchoolContext scope, String dispositivoId, boolean activo, boolean rotar) {
        scope.require(GESTIONAR_DISPOSITIVOS);
        String id = segmento(dispositivoId);
        return repository.transaction(scope, session -> {
            verificarScopeTotal(session);
            var anterior = session.get(DISPOSITIVOS, id);
            long version = anterior.map(doc -> {
                if (rotar || !Objects.equals(doc.get("activo"), activo)) {
                    return siguienteVersion(doc, "versionCredencial");
                }
                return version(doc, "versionCredencial");
            }).orElse(1L);
            var datos = new java.util.HashMap<>(anterior.orElseGet(Map::of));
            datos.put("idDispositivo", id);
            datos.put("activo", activo);
            datos.put("versionCredencial", version);
            guardar(session, DISPOSITIVOS, id, datos, anterior.isPresent());
            return version;
        });
    }

    public void asignarLector(SchoolContext scope, String dispositivoId, String referenciaLector,
                              String alumnoId, boolean activo) {
        asignarLector(scope, dispositivoId, referenciaLector, alumnoId, activo, null);
    }

    public void asignarFingerprint(SchoolContext scope, String dispositivoId, long fingerprint,
                                   String referenciaLector, String alumnoId, boolean activo) {
        if (mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(fingerprint) == null) {
            throw new IllegalArgumentException("Identificador de huella fuera de rango.");
        }
        asignarLector(scope, dispositivoId, referenciaLector == null ? Long.toString(fingerprint) : referenciaLector,
                alumnoId, activo, fingerprint);
    }

    private void asignarLector(SchoolContext scope, String dispositivoId, String referenciaLector,
                              String alumnoId, boolean activo, Long fingerprint) {
        scope.require(GESTIONAR_DISPOSITIVOS);
        String dispositivo = segmento(dispositivoId);
        String referencia = segmento(referenciaLector);
        repository.transaction(scope, session -> {
            verificarScopeTotal(session);
            if (session.get(ALUMNOS, alumnoId).filter(doc -> Boolean.TRUE.equals(doc.get("activo"))
                        && (fingerprint == null || fingerprint.equals(mx.edu.cetis117.asistencia.escuela.FingerprintId.parse(
                                doc.get("fingerprintId"))))).isEmpty()
                    || session.get(DISPOSITIVOS, dispositivo).filter(doc -> Boolean.TRUE.equals(doc.get("activo"))).isEmpty()) {
                throw new IllegalArgumentException("El alumno o dispositivo no está disponible.");
            }
            String id = dispositivo + ":" + referencia;
            var actual = session.get(ASIGNACIONES_LECTOR, id);
            guardar(session, ASIGNACIONES_LECTOR, id, Map.of(
                    "idDispositivo", dispositivo, "idAlumno", alumnoId, "activo", activo
            ), actual.isPresent());
            return null;
        });
    }

    public void guardarPoliticaOperativa(SchoolContext scope, boolean requiereAutorizacionSalida,
                                         int minutosToleranciaSalida) {
        scope.require(GESTIONAR_CONFIGURACION);
        if (minutosToleranciaSalida < 0 || minutosToleranciaSalida > 120) {
            throw new IllegalArgumentException("La tolerancia debe estar entre 0 y 120 minutos.");
        }
        repository.transaction(scope, session -> {
            verificarScopeTotal(session);
            var anterior = session.get(CONFIGURACION, "operacion");
            var nuevo = new java.util.HashMap<>(anterior.orElseGet(Map::of));
            nuevo.put("requiereAutorizacionSalida", requiereAutorizacionSalida);
            nuevo.put("minutosToleranciaSalida", minutosToleranciaSalida);
            guardar(session, CONFIGURACION, "operacion", nuevo, anterior.isPresent());
            return null;
        });
    }

    private static void validarPermisos(Membresia detalle) {
        Set<SchoolPermission> permitidos = switch (detalle.rol()) {
            case ADMINISTRADOR -> Set.of(IMPORTAR, EXPORTAR);
            case PERSONAL -> Set.of(LEER, MONITOREAR, IMPORTAR, EXPORTAR, GESTIONAR_AUTORIZACIONES);
            case TUTOR -> Set.of();
        };
        if (!permitidos.containsAll(detalle.permisos())
                || (detalle.rol() != Rol.PERSONAL && !detalle.grupos().isEmpty())) {
            throw new IllegalArgumentException("Permisos o grupos incompatibles con el rol.");
        }
    }

    private static boolean administradorActivo(Map<String, Object> doc) {
        return Boolean.TRUE.equals(doc.get("activo"))
                && List.of("ADMINISTRADOR", "SYSADMIN").contains(doc.getOrDefault("rol", ""));
    }

    private static void verificarScopeTotal(SchoolRepository.Session session) {
        if (!session.hasSchoolWideScope()) {
            throw new SchoolAccessDeniedException();
        }
    }

    private static long version(Map<String, Object> doc, String campo) {
        if (doc.get(campo) instanceof Number numero && numero.longValue() > 0) {
            return numero.longValue();
        }
        return 1;
    }

    private static long siguienteVersion(Map<String, Object> doc, String campo) {
        return Math.incrementExact(version(doc, campo));
    }

    private static String segmento(String dato) {
        if (dato == null || !dato.matches("[A-Za-z0-9_-]{1,128}")) {
            throw new IllegalArgumentException("Identificador inválido.");
        }
        return dato;
    }

    private static void guardar(SchoolRepository.Session session, SchoolCollection collection,
                                String id, Map<String, Object> datos, boolean existe) {
        if (existe) {
            session.set(collection, id, datos);
        } else {
            session.create(collection, id, datos);
        }
    }

    public enum Rol { ADMINISTRADOR, PERSONAL, TUTOR }

    public record Membresia(Rol rol, boolean activo, Set<SchoolPermission> permisos, Set<String> grupos) {
        public Membresia {
            Objects.requireNonNull(rol);
            permisos = Set.copyOf(permisos);
            grupos = Set.copyOf(grupos);
        }
    }
}
