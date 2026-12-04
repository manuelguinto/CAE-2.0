package mx.edu.cetis117.asistencia.escuela;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Transaction;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@Service
public class SchoolAccess {
    enum Role { SUPERUSUARIO, ADMINISTRADOR, PERSONAL, TUTOR, DISPOSITIVO }

    record Scope(Role role, Set<String> groups, ZoneId zoneId) {}

    public record SchoolSummary(String escuelaId, String nombre) {}

    private static final Set<SchoolPermission> PERSONAL_PERMISSIONS = Set.of(
            SchoolPermission.LEER, SchoolPermission.MONITOREAR, SchoolPermission.EXPORTAR, SchoolPermission.IMPORTAR,
            SchoolPermission.GESTIONAR_AUTORIZACIONES);

    private final Firestore firestore;

    public SchoolAccess(Firestore firestore) {
        this.firestore = firestore;
    }

    public SchoolContext authorize(SchoolPrincipal principal, String escuelaId, SchoolPermission permission) {
        if (principal == null || permission == null) {
            throw new SchoolAccessDeniedException();
        }
        SchoolContext context = new SchoolContext(principal, escuelaId, permission);
        return await(firestore.runTransaction(tx -> {
            revalidate(tx, school(context), context);
            return context;
        }));
    }

    public List<SchoolSummary> listSchools(SchoolPrincipal principal) {
        if (principal == null || principal.kind() != SchoolPrincipal.Kind.PERSONA) {
            throw new SchoolAccessDeniedException();
        }
        DocumentReference account = firestore.collection("cuentas").document(principal.actorId());
        return await(firestore.runTransaction(tx -> {
            var canonical = tx.get(systemUser(principal.actorId())).get();
            if (canonical.exists()) {
                requireActive(canonical);
                String assigned = canonical.getString("escuelaId");
                if (assigned == null || assigned.isBlank()) return List.of();
                var school = firestore.collection("escuelas").document(SchoolPrincipal.documentId(assigned));
                var membership = tx.get(school.collection("membresias").document(principal.actorId())).get();
                var institution = tx.get(school).get();
                if (!active(membership) || !active(institution)) return List.of();
                String name = institution.get("nombre") instanceof String value ? value : assigned;
                return List.of(new SchoolSummary(assigned, name));
            }
            var identity = tx.get(account).get();
            requireActive(identity);
            var candidates = tx.get(account.collection("escuelas")).get().getDocuments();
            var schools = new ArrayList<SchoolSummary>();
            for (var candidate : candidates) {
                if (Boolean.FALSE.equals(candidate.get("activo"))
                        || (identity.get("escuelaId") instanceof String assigned && !assigned.equals(candidate.getId()))) {
                    continue;
                }
                String schoolId;
                try {
                    schoolId = SchoolPrincipal.documentId(candidate.getId());
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                var school = firestore.collection("escuelas").document(schoolId);
                var membership = tx.get(school.collection("membresias").document(principal.actorId())).get();
                if (!active(membership) || roleOf(membership) == null) {
                    continue;
                }
                var institution = tx.get(school).get();
                if (active(institution)) {
                    String name = institution.get("nombre") instanceof String value ? value : schoolId;
                    schools.add(new SchoolSummary(schoolId, name));
                }
            }
            return schools.stream().sorted(Comparator.comparing(SchoolSummary::escuelaId)).toList();
        }));
    }

    DocumentReference school(SchoolContext context) {
        return firestore.collection("escuelas").document(context.escuelaId());
    }

    Scope revalidate(Transaction transaction, DocumentReference school, SchoolContext context) throws Exception {
        SchoolPrincipal actor = context.principal();
        if (actor.kind() == SchoolPrincipal.Kind.DISPOSITIVO && !context.escuelaId().equals(actor.escuelaId())) {
            throw new SchoolAccessDeniedException();
        }
        var user = systemUser(actor.actorId());
        var membership = school.collection("membresias").document(actor.actorId());
        var humanDocuments = actor.kind() == SchoolPrincipal.Kind.DISPOSITIVO
                ? List.<DocumentSnapshot>of() : transaction.getAll(school, user, membership).get();
        var schoolData = humanDocuments.isEmpty() ? transaction.get(school).get() : humanDocuments.get(0);
        requireActive(schoolData);
        ZoneId zoneId = zoneId(schoolData);
        if (actor.kind() == SchoolPrincipal.Kind.DISPOSITIVO) {
            var device = transaction.get(school.collection("dispositivos").document(actor.actorId())).get();
            requireActive(device);
            Object deviceVersion = device.get("versionCredencial");
            if (!(deviceVersion instanceof Long version) || version != actor.versionCredencial()) {
                throw new SchoolAccessDeniedException();
            }
            if (context.permission() != SchoolPermission.REGISTRAR_ASISTENCIA) {
                throw new SchoolPermissionDeniedException();
            }
            return new Scope(Role.DISPOSITIVO, Set.of(), zoneId);
        }

        var canonical = humanDocuments.get(1);
        var identity = canonical.exists() ? canonical
                : transaction.get(firestore.collection("cuentas").document(actor.actorId())).get();
        requireActive(identity);
        Object assigned = identity.get("escuelaId");
        if ((canonical.exists() || assigned != null) && !context.escuelaId().equals(assigned)) {
            throw new SchoolAccessDeniedException();
        }
        var member = humanDocuments.get(2);
        requireActive(member);
        var role = canonical.exists()
                ? (Boolean.TRUE.equals(canonical.get("EsSuperUsuario")) ? Role.SUPERUSUARIO : Role.ADMINISTRADOR)
                : roleOf(member);
        if (role == Role.ADMINISTRADOR || role == Role.SUPERUSUARIO) {
            if (context.permission() == SchoolPermission.REGISTRAR_ASISTENCIA
                    || (role == Role.ADMINISTRADOR
                        && context.permission() == SchoolPermission.GESTIONAR_MEMBRESIAS)
                    || ((context.permission() == SchoolPermission.IMPORTAR || context.permission() == SchoolPermission.EXPORTAR)
                        && !hasExplicitPermission(member, context.permission()))) {
                throw new SchoolPermissionDeniedException();
            }
            return new Scope(role, Set.of(), zoneId);
        }
        if (role == Role.PERSONAL && PERSONAL_PERMISSIONS.contains(context.permission())
                && hasExplicitPermission(member, context.permission())) {
            var groups = member.get("gruposAsignados") instanceof List<?> values
                    ? values.stream().filter(String.class::isInstance).map(String.class::cast).collect(Collectors.toUnmodifiableSet())
                    : Set.<String>of();
            return new Scope(Role.PERSONAL, groups, zoneId);
        }
        if (role == Role.TUTOR && context.permission() == SchoolPermission.LEER) {
            return new Scope(Role.TUTOR, Set.of(), zoneId);
        }
        throw new SchoolPermissionDeniedException();
    }

    private DocumentReference systemUser(String uid) {
        return firestore.collection("CAEUsuariosSistema").document(uid);
    }

    private static Role roleOf(DocumentSnapshot member) {
        Object value = member.get("rol");
        if (value instanceof String role) {
            return switch (role) {
                case "SUPERUSUARIO" -> Role.SUPERUSUARIO;
                case "ADMINISTRADOR", "SYSADMIN" -> Role.ADMINISTRADOR;
                case "PERSONAL" -> Role.PERSONAL;
                case "TUTOR" -> Role.TUTOR;
                default -> null;
            };
        }
        return null;
    }

    private static boolean hasExplicitPermission(DocumentSnapshot member, SchoolPermission permission) {
        return member.get("permisos") instanceof List<?> permissions && permissions.contains(permission.name());
    }

    private static void requireActive(DocumentSnapshot document) {
        if (!active(document)) {
            throw new SchoolAccessDeniedException();
        }
    }

    private static boolean active(DocumentSnapshot document) {
        return document.exists() && Boolean.TRUE.equals(document.get("activo"));
    }

    private static ZoneId zoneId(DocumentSnapshot school) {
        Object value = school.get("zonaHoraria");
        if (value == null) {
            return ZoneId.of("UTC");
        }
        try {
            if (value instanceof String zone) {
                return ZoneId.of(zone);
            }
        } catch (DateTimeException ignored) {
            // Invalid explicit school settings fail closed.
        }
        throw new IllegalStateException("Zona horaria escolar inválida.");
    }

    static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operación escolar interrumpida.", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            while (cause instanceof ExecutionException || cause instanceof java.util.concurrent.CompletionException
                    || cause instanceof com.google.api.gax.rpc.ApiException) {
                cause = cause.getCause();
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("No se pudo completar la operación escolar.", ex.getCause());
        }
    }
}
