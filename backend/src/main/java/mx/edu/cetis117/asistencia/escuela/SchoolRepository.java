package mx.edu.cetis117.asistencia.escuela;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes;
import org.springframework.stereotype.Repository;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Repository
public class SchoolRepository {
    private static final java.security.SecureRandom TUTOR_CODES = new java.security.SecureRandom();
    public record ExitPolicy(boolean requiresAuthorization, long toleranceMinutes) {}

    @FunctionalInterface
    public interface Work<T> {
        T apply(Session session) throws Exception;
    }

    private final Firestore firestore;
    private final SchoolAccess access;
    private final SystemAccessCodes codes;

    public SchoolRepository(Firestore firestore, SchoolAccess access, SystemAccessCodes codes) {
        this.firestore = firestore;
        this.access = access;
        this.codes = codes;
    }

    public <T> T transaction(SchoolContext context, Work<T> work) {
        return transaction(context, work, com.google.cloud.firestore.TransactionOptions.create());
    }

    public <T> T readOnly(SchoolContext context, Work<T> work) {
        return transaction(context, work, com.google.cloud.firestore.TransactionOptions.createReadOnlyOptionsBuilder().build());
    }

    private <T> T transaction(SchoolContext context, Work<T> work, com.google.cloud.firestore.TransactionOptions options) {
        if (context == null) {
            throw new SchoolAccessDeniedException();
        }
        return SchoolAccess.await(firestore.runTransaction(tx -> {
            DocumentReference school = access.school(context);
            SchoolAccess.Scope scope = access.revalidate(tx, school, context);
            var session = new Session(tx, school, context, scope, codes);
            try {
                T result = work.apply(session);
                session.flush();
                return result;
            } finally {
                session.open = false;
            }
        }, options));
    }

    public static final class Session {
        private enum Action { CREATE, SET, DELETE }
        private record Mutation(Action action, Map<String, Object> data) {}

        private final Transaction tx;
        private final DocumentReference school;
        private final SchoolContext context;
        private final SchoolAccess.Scope scope;
        private final SystemAccessCodes codes;
        private final Map<DocumentReference, Mutation> pending = new LinkedHashMap<>();
        private Map<Long, String> schoolFingerprints;
        private boolean open = true;

        private Session(Transaction tx, DocumentReference school, SchoolContext context, SchoolAccess.Scope scope, SystemAccessCodes codes) {
            this.tx = tx;
            this.school = school;
            this.context = context;
            this.scope = scope;
            this.codes = codes;
        }

        public String emitirCodigoTutor(String alumnoId) throws Exception {
            return emitirCodigoTutor(alumnoId, null);
        }

        public String emitirCodigoTutor(String alumnoId, String anterior) throws Exception {
            checkOpen();
            if (context.permission() != SchoolPermission.GESTIONAR_ALUMNOS) throw new SchoolAccessDeniedException();
            for (int intento = 0; intento < 10; intento++) {
                String codigo = String.format(java.util.Locale.ROOT, "%06d", TUTOR_CODES.nextInt(1_000_000));
                if (codigo.equals(anterior)) continue;
                var index = codes.availableTutorCode(tx, codigo);
                if (index.isPresent()) {
                    stage(index.get(), Action.CREATE, Map.of("escuelaId", school.getId(), "idAlumno", alumnoId));
                    return codigo;
                }
            }
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "No se pudo asignar un código de tutor.");
        }

        public long reservarFingerprint(String alumnoId, Long solicitado) {
            checkOpen();
            if (context.permission() != SchoolPermission.GESTIONAR_ALUMNOS
                    && context.permission() != SchoolPermission.IMPORTAR) throw new SchoolAccessDeniedException();
            if (schoolFingerprints == null) {
                schoolFingerprints = new LinkedHashMap<>();
                var students = collection(SchoolCollection.ALUMNOS);
                for (var doc : SchoolAccess.await(tx.get(students.select("fingerprintId"))).getDocuments()) {
                    Long id = FingerprintId.parse(doc.get("fingerprintId"));
                    if (id == null && !doc.contains("fingerprintId")) id = FingerprintId.parse(doc.getId());
                    if (id != null) guardarPropietarioHuella(id, doc.getId());
                }
                var assignments = collection(SchoolCollection.ASIGNACIONES_LECTOR);
                for (var doc : SchoolAccess.await(tx.get(assignments.select("idAlumno"))).getDocuments()) {
                    String id = doc.getId();
                    Long slot = FingerprintId.parse(id.substring(id.lastIndexOf(':') + 1));
                    String owner = doc.getString("idAlumno");
                    if (slot != null && owner != null) guardarPropietarioHuella(slot, owner);
                }
            }
            if (solicitado != null) {
                if (FingerprintId.parse(solicitado) == null || !intentarReservarFingerprint(alumnoId, solicitado)) {
                    throw new mx.edu.cetis117.asistencia.escuela.dominio.SchoolEventConflictException();
                }
                return solicitado;
            }
            Long suggested = FingerprintId.parse(alumnoId);
            if (suggested != null && intentarReservarFingerprint(alumnoId, suggested)) return suggested;
            for (long slot = 1; slot <= FingerprintId.MAX; slot++) {
                if (intentarReservarFingerprint(alumnoId, slot)) return slot;
            }
            throw new IllegalArgumentException("El plantel agotó los identificadores de lector disponibles.");
        }

        private void guardarPropietarioHuella(long slot, String owner) {
            schoolFingerprints.merge(slot, owner, (first, second) -> first.equals(second) ? first : "");
        }

        private boolean intentarReservarFingerprint(String alumnoId, long slot) {
            String owner = schoolFingerprints.get(slot);
            if (owner != null && !alumnoId.equals(owner)) return false;
            var reference = document(SchoolCollection.CLAVES_UNICAS, "huella-" + slot);
            var reservation = read(reference);
            if (reservation.isPresent()) return alumnoId.equals(reservation.get().get("idAlumno"));
            stage(reference, Action.CREATE, Map.of("idAlumno", alumnoId));
            schoolFingerprints.put(slot, alumnoId);
            return true;
        }

        public SchoolPrincipal.Kind actorKind() { return context.principal().kind(); }
        public ZoneId zoneId() { return scope.zoneId(); }

        public ExitPolicy exitPolicy() {
            checkOpen();
            if (!Set.of(SchoolPermission.MONITOREAR, SchoolPermission.REGISTRAR_ASISTENCIA)
                    .contains(context.permission())) {
                throw new SchoolAccessDeniedException();
            }
            var parameters = read(document(SchoolCollection.CONFIGURACION, "operacion")).orElse(Map.of());
            var raw = parameters.get("minutosToleranciaSalida");
            long tolerance = (raw instanceof Number n && n.longValue() >= 0 && n.longValue() <= 1440)
                    ? n.longValue() : 20;
            return new ExitPolicy(!Boolean.FALSE.equals(parameters.get("requiereAutorizacionSalida")), tolerance);
        }

        public boolean hasSchoolWideScope() {
            return scope.role() == SchoolAccess.Role.ADMINISTRADOR
                    || scope.role() == SchoolAccess.Role.SUPERUSUARIO;
        }

        public boolean hasGroup(String idGrupo) {
            checkOpen();
            return idGrupo != null && (hasSchoolWideScope()
                    || scope.role() == SchoolAccess.Role.PERSONAL && scope.groups().contains(idGrupo));
        }

        public boolean hasStudent(String idAlumno) {
            checkOpen();
            if (idAlumno == null) {
                return false;
            }
            if (hasSchoolWideScope()) {
                return true;
            }
            return switch (scope.role()) {
                case PERSONAL -> read(document(SchoolCollection.ALUMNOS, idAlumno))
                        .map(alumno -> hasGroup(string(alumno, "idGrupo"))).orElse(false);
                case TUTOR -> activeAssociation(SchoolCollection.VINCULOS_TUTOR, "uid", idAlumno);
                case DISPOSITIVO -> activeAssociation(SchoolCollection.ASIGNACIONES_LECTOR, "idDispositivo", idAlumno);
                default -> false;
            };
        }

        public Optional<Map<String, Object>> get(SchoolCollection collection, String id) {
            checkRead(collection);
            return read(document(collection, id)).filter(data -> visible(collection, id, data));
        }

        public Map<String, Map<String, Object>> list(SchoolCollection collection) {
            checkRead(collection);
            if (collection == SchoolCollection.DEDUPLICACION || collection == SchoolCollection.CLAVES_UNICAS) {
                throw new SchoolAccessDeniedException();
            }
            CollectionReference ref = collection(collection);
            return search(ref, ref, (id, data) -> visible(collection, id, data));
        }

        public Map<String, Map<String, Object>> findByStudent(SchoolCollection collection, String idAlumno) {
            checkRead(collection);
            if (collection != SchoolCollection.REGISTROS && collection != SchoolCollection.SUSPENSIONES) {
                throw new IllegalArgumentException("Colección sin búsqueda por alumno.");
            }
            SchoolPrincipal.documentId(idAlumno);
            if (!hasStudent(idAlumno)) {
                return Map.of();
            }
            CollectionReference ref = collection(collection);
            return search(ref, ref.whereEqualTo("idAlumno", idAlumno),
                    (id, data) -> idAlumno.equals(data.get("idAlumno")) && visible(collection, id, data));
        }

        public Map<String, SchoolAttendanceTimeline.Event> eventosBitacora(
                String alumnoId, String grupoId) throws Exception {
            checkOpen();
            if (context.permission() != SchoolPermission.LEER || !hasSchoolWideScope()) {
                throw new SchoolAccessDeniedException();
            }
            return SchoolAttendanceTimeline.listar(tx, school, alumnoId, grupoId, zoneId());
        }

        public void create(SchoolCollection collection, String id, Map<String, Object> data) {
            mutate(collection, id, data, Action.CREATE);
        }

        public void set(SchoolCollection collection, String id, Map<String, Object> data) {
            mutate(collection, id, data, Action.SET);
        }

        public void synchronizeMembershipIndex(String uid) {
            checkOpen();
            if (context.permission() != SchoolPermission.GESTIONAR_MEMBRESIAS || !hasSchoolWideScope()) {
                throw new SchoolAccessDeniedException();
            }
            var memberRef = document(SchoolCollection.MEMBRESIAS, uid);
            var mutation = pending.get(memberRef);
            if (mutation == null || mutation.action() == Action.DELETE) {
                throw new IllegalStateException("Falta el cambio de membresía de la transacción.");
            }
            var database = school.getFirestore();
            var canonical = database.collection("CAEUsuariosSistema").document(SchoolPrincipal.documentId(uid));
            var managed = read(canonical);
            boolean enabled = Boolean.TRUE.equals(mutation.data().get("activo"));
            if (managed.isPresent()) {
                if (!context.escuelaId().equals(managed.get().get("escuelaId"))
                        || (enabled && !Boolean.TRUE.equals(managed.get().get("activo")))) {
                    throw new SchoolAccessDeniedException();
                }
                return;
            }
            var account = database.collection("cuentas").document(uid);
            var pointer = account.collection("escuelas").document(context.escuelaId());
            if (enabled && read(account).filter(doc -> Boolean.TRUE.equals(doc.get("activo"))
                    && (doc.get("escuelaId") == null || context.escuelaId().equals(doc.get("escuelaId")))).isEmpty()) {
                throw new SchoolAccessDeniedException();
            }
            boolean exists = read(pointer).isPresent();
            if (enabled || exists) {
                stage(pointer, exists ? Action.SET : Action.CREATE, Map.of("activo", enabled));
            }
        }

        public void delete(SchoolCollection collection, String id) {
            mutate(collection, id, Map.of(), Action.DELETE);
        }

        public Optional<Map<String, Object>> getHorario(String grupoId, String horarioId) {
            CollectionReference horarios = horarios(grupoId, false);
            return read(horarios.document(SchoolPrincipal.documentId(horarioId)));
        }

        public Map<String, Map<String, Object>> listHorarios(String grupoId) {
            CollectionReference horarios = horarios(grupoId, false);
            return search(horarios, horarios, (id, data) -> true);
        }

        public Map<String, Map<String, Object>> horariosSalida(Iterable<String> grupos, java.time.LocalDate fecha) {
            checkOpen();
            if (context.permission() != SchoolPermission.MONITOREAR) {
                throw new SchoolAccessDeniedException();
            }
            var refs = new ArrayList<DocumentReference>();
            var ids = java.util.List.of(fecha.toString(),
                    fecha.getDayOfWeek().name().toLowerCase(java.util.Locale.ROOT), "base");
            for (String grupo : grupos) {
                if (!hasGroup(grupo)) throw new SchoolAccessDeniedException();
                var collection = document(SchoolCollection.GRUPOS, grupo).collection("horarios");
                ids.forEach(id -> refs.add(collection.document(id)));
            }
            var result = new LinkedHashMap<String, Map<String, Object>>();
            if (!refs.isEmpty()) {
                for (var snapshot : SchoolAccess.await(tx.getAll(refs.toArray(DocumentReference[]::new)))) {
                    if (snapshot.exists()) {
                        result.putIfAbsent(snapshot.getReference().getParent().getParent().getId(), copy(snapshot.getData()));
                    }
                }
            }
            return Collections.unmodifiableMap(result);
        }

        public void setHorario(String grupoId, String horarioId, Map<String, Object> data) {
            var ref = horarios(grupoId, true).document(SchoolPrincipal.documentId(horarioId));
            data = copy(data);
            rejectExternalValues(data);
            stage(ref, read(ref).isPresent() ? Action.SET : Action.CREATE, data);
        }

        public void createHorario(String grupoId, String horarioId, Map<String, Object> data) {
            var ref = horarios(grupoId, true).document(SchoolPrincipal.documentId(horarioId));
            data = copy(data);
            rejectExternalValues(data);
            if (read(ref).isPresent()) {
                throw new SchoolAccessDeniedException();
            }
            stage(ref, Action.CREATE, data);
        }

        private CollectionReference horarios(String grupoId, boolean write) {
            checkOpen();
            SchoolPermission permission = context.permission();
            if (write ? permission != SchoolPermission.GESTIONAR_HORARIOS
                    : !Set.of(SchoolPermission.LEER, SchoolPermission.GESTIONAR_HORARIOS,
                        SchoolPermission.MONITOREAR, SchoolPermission.REGISTRAR_ASISTENCIA).contains(permission)) {
                throw new SchoolAccessDeniedException();
            }
            if (!hasGroup(grupoId) && !(!write && scope.role() == SchoolAccess.Role.DISPOSITIVO && deviceHasGroup(grupoId))) {
                throw new SchoolAccessDeniedException();
            }
            var group = document(SchoolCollection.GRUPOS, grupoId);
            if (read(group).isEmpty()) {
                throw new SchoolAccessDeniedException();
            }
            return group.collection("horarios");
        }

        private void checkRead(SchoolCollection collection) {
            checkOpen();
            boolean allowed = switch (context.permission()) {
                case LEER -> switch (collection) {
                    case GRUPOS, ALUMNOS, REGISTROS, SUSPENSIONES, VINCULOS_TUTOR -> true;
                    default -> false;
                };
                case MONITOREAR -> switch (collection) {
                    case GRUPOS, ALUMNOS, REGISTROS, SUSPENSIONES, AUTORIZACIONES -> true;
                    default -> false;
                };
                case EXPORTAR -> Set.of(SchoolCollection.GRUPOS, SchoolCollection.ALUMNOS, SchoolCollection.REGISTROS).contains(collection);
                case IMPORTAR -> Set.of(SchoolCollection.GRUPOS, SchoolCollection.ALUMNOS, SchoolCollection.CLAVES_UNICAS).contains(collection);
                case GESTIONAR_GRUPOS, GESTIONAR_HORARIOS -> Set.of(SchoolCollection.GRUPOS, SchoolCollection.ALUMNOS).contains(collection);
                case GESTIONAR_ALUMNOS -> Set.of(SchoolCollection.ALUMNOS, SchoolCollection.GRUPOS,
                        SchoolCollection.VINCULOS_TUTOR, SchoolCollection.CLAVES_UNICAS).contains(collection);
                case GESTIONAR_AUTORIZACIONES -> Set.of(SchoolCollection.AUTORIZACIONES, SchoolCollection.GRUPOS,
                        SchoolCollection.ALUMNOS, SchoolCollection.REGISTROS).contains(collection);
                case GESTIONAR_SUSPENSIONES -> Set.of(SchoolCollection.SUSPENSIONES, SchoolCollection.ALUMNOS).contains(collection);
                case GESTIONAR_MEMBRESIAS -> Set.of(SchoolCollection.MEMBRESIAS, SchoolCollection.GRUPOS).contains(collection);
                case GESTIONAR_DISPOSITIVOS -> Set.of(SchoolCollection.DISPOSITIVOS, SchoolCollection.ASIGNACIONES_LECTOR,
                        SchoolCollection.ALUMNOS).contains(collection);
                case GESTIONAR_CONFIGURACION -> collection == SchoolCollection.CONFIGURACION;
                case REGISTRAR_ASISTENCIA -> Set.of(SchoolCollection.ASIGNACIONES_LECTOR, SchoolCollection.ALUMNOS,
                        SchoolCollection.DISPOSITIVOS, SchoolCollection.GRUPOS, SchoolCollection.REGISTROS, SchoolCollection.SUSPENSIONES,
                        SchoolCollection.CONFIGURACION, SchoolCollection.AUTORIZACIONES, SchoolCollection.DEDUPLICACION).contains(collection);
            };
            if (!allowed) {
                throw new SchoolAccessDeniedException();
            }
        }

        private void checkWrite(SchoolCollection collection, Action action) {
            checkOpen();
            boolean allowed = switch (context.permission()) {
                case IMPORTAR -> collection == SchoolCollection.CLAVES_UNICAS
                        || action != Action.DELETE && Set.of(SchoolCollection.GRUPOS, SchoolCollection.ALUMNOS).contains(collection);
                case GESTIONAR_GRUPOS -> action != Action.DELETE && collection == SchoolCollection.GRUPOS;
                case GESTIONAR_ALUMNOS -> Set.of(SchoolCollection.ALUMNOS, SchoolCollection.VINCULOS_TUTOR,
                        SchoolCollection.CLAVES_UNICAS).contains(collection)
                        && (action != Action.DELETE || collection == SchoolCollection.CLAVES_UNICAS);
                case GESTIONAR_AUTORIZACIONES -> action != Action.DELETE && collection == SchoolCollection.AUTORIZACIONES;
                case GESTIONAR_SUSPENSIONES -> action != Action.DELETE && collection == SchoolCollection.SUSPENSIONES;
                case GESTIONAR_MEMBRESIAS -> action != Action.DELETE && collection == SchoolCollection.MEMBRESIAS;
                case GESTIONAR_DISPOSITIVOS -> action != Action.DELETE
                        && Set.of(SchoolCollection.DISPOSITIVOS, SchoolCollection.ASIGNACIONES_LECTOR).contains(collection);
                case GESTIONAR_CONFIGURACION -> action != Action.DELETE && collection == SchoolCollection.CONFIGURACION;
                case REGISTRAR_ASISTENCIA -> action != Action.DELETE && collection == SchoolCollection.REGISTROS
                        || action == Action.CREATE && collection == SchoolCollection.DEDUPLICACION;
                default -> false;
            };
            if (!allowed) {
                throw new SchoolAccessDeniedException();
            }
        }

        private boolean visible(SchoolCollection collection, String id, Map<String, Object> data) {
            if (hasSchoolWideScope()) {
                return true;
            }
            return switch (scope.role()) {
                case PERSONAL -> switch (collection) {
                    case GRUPOS -> hasGroup(id);
                    case ALUMNOS -> hasGroup(string(data, "idGrupo"));
                    case REGISTROS, SUSPENSIONES -> hasStudent(string(data, "idAlumno"));
                    case AUTORIZACIONES -> switch (String.valueOf(data.get("tipo"))) {
                        case "GENERAL" -> context.permission() == SchoolPermission.MONITOREAR;
                        case "ALUMNO" -> hasStudent(string(data, "idAlumno"));
                        case "GRUPO" -> hasGroup(string(data, "idGrupo"));
                        default -> false;
                    };
                    case CLAVES_UNICAS -> context.permission() == SchoolPermission.IMPORTAR
                            && hasStudent(string(data, "idAlumno"));
                    default -> false;
                };
                case TUTOR -> switch (collection) {
                    case ALUMNOS -> hasStudent(id);
                    case REGISTROS -> hasStudent(string(data, "idAlumno"));
                    case VINCULOS_TUTOR -> context.actorId().equals(data.get("uid")) && Boolean.TRUE.equals(data.get("activo"));
                    default -> false;
                };
                case DISPOSITIVO -> switch (collection) {
                    case GRUPOS -> deviceHasGroup(id);
                    case ALUMNOS -> hasStudent(id);
                    case REGISTROS, SUSPENSIONES -> hasStudent(string(data, "idAlumno"));
                    case AUTORIZACIONES -> Boolean.TRUE.equals(data.get("activo"))
                            && ("GENERAL".equals(data.get("tipo"))
                                || hasStudent(string(data, "idAlumno"))
                                || deviceHasGroup(string(data, "idGrupo")));
                    case DISPOSITIVOS -> context.actorId().equals(id);
                    case ASIGNACIONES_LECTOR -> context.actorId().equals(data.get("idDispositivo"))
                            && id.startsWith(context.actorId() + ":");
                    case DEDUPLICACION -> id.startsWith(context.actorId() + ":");
                    case CONFIGURACION -> "operacion".equals(id);
                    default -> false;
                };
                default -> false;
            };
        }

        private boolean activeAssociation(SchoolCollection association, String actorField, String idAlumno) {
            var ref = collection(association);
            var query = ref.whereEqualTo(actorField, context.actorId()).whereEqualTo("idAlumno", idAlumno);
            return !search(ref, query, (id, data) -> context.actorId().equals(data.get(actorField))
                    && idAlumno.equals(data.get("idAlumno")) && Boolean.TRUE.equals(data.get("activo"))).isEmpty();
        }

        private boolean deviceHasGroup(String idGrupo) {
            if (idGrupo == null) {
                return false;
            }
            var ref = collection(SchoolCollection.ASIGNACIONES_LECTOR);
            var assignments = search(ref, ref.whereEqualTo("idDispositivo", context.actorId()),
                    (id, data) -> context.actorId().equals(data.get("idDispositivo")) && Boolean.TRUE.equals(data.get("activo")));
            return assignments.values().stream().map(data -> string(data, "idAlumno")).filter(Objects::nonNull)
                    .map(id -> read(document(SchoolCollection.ALUMNOS, id)))
                    .flatMap(Optional::stream).anyMatch(student -> idGrupo.equals(student.get("idGrupo")));
        }

        private void mutate(SchoolCollection collection, String id, Map<String, Object> data, Action action) {
            checkWrite(collection, action);
            var ref = document(collection, id);
            var previous = read(ref);
            if (action == Action.CREATE ? previous.isPresent()
                    : previous.isEmpty() || !visible(collection, id, previous.orElseThrow())) {
                throw new SchoolAccessDeniedException();
            }
            if (action != Action.DELETE) {
                data = copy(data);
                if (!visible(collection, id, data)) {
                    throw new SchoolAccessDeniedException();
                }
                rejectExternalValues(data);
                checkReferences(collection, id, action, previous, data);
            }
            stage(ref, action, data);
        }

        private void checkReferences(SchoolCollection collection, String id, Action action,
                                     Optional<Map<String, Object>> previous, Map<String, Object> data) {
            switch (collection) {
                case ALUMNOS -> requireReference(SchoolCollection.GRUPOS, data, "idGrupo");
                case SUSPENSIONES, VINCULOS_TUTOR, ASIGNACIONES_LECTOR, CLAVES_UNICAS ->
                        requireReference(SchoolCollection.ALUMNOS, data, "idAlumno");
                case REGISTROS -> {
                    var student = requireReference(SchoolCollection.ALUMNOS, data, "idAlumno");
                    requireReference(SchoolCollection.DISPOSITIVOS, data, "idDispositivo");
                    requireReference(SchoolCollection.GRUPOS, data, "idGrupo");
                    if (action == Action.CREATE && !Objects.equals(student.get("idGrupo"), data.get("idGrupo"))) {
                        throw new SchoolAccessDeniedException();
                    }
                    checkAttendanceDevices(action, previous, data);
                    verifyOptionalReference(SchoolCollection.AUTORIZACIONES, data, "idAutorizacion");
                    verifyOptionalReference(SchoolCollection.AUTORIZACIONES, data, "idAutorizacionEntrada");
                }
                case AUTORIZACIONES -> {
                    verifyOptionalReference(SchoolCollection.ALUMNOS, data, "idAlumno");
                    verifyOptionalReference(SchoolCollection.GRUPOS, data, "idGrupo");
                    verifyOptionalReference(SchoolCollection.REGISTROS, data, "idRegistro");
                    if ((data.get("idAlumno") != null && !hasStudent(string(data, "idAlumno")))
                            || (data.get("idGrupo") != null && !hasGroup(string(data, "idGrupo")))) {
                        throw new SchoolAccessDeniedException();
                    }
                    if (data.get("idRegistro") != null) {
                        var linked = read(document(SchoolCollection.REGISTROS, string(data, "idRegistro"))).orElseThrow();
                        if (!hasStudent(string(linked, "idAlumno"))) {
                            throw new SchoolAccessDeniedException();
                        }
                    }
                }
                case DEDUPLICACION -> {
                    if (!id.startsWith(context.actorId() + ":")) {
                        throw new SchoolAccessDeniedException();
                    }
                    verifyOptionalReference(SchoolCollection.REGISTROS, data, "idRegistro");
                }
                default -> { }
            }
            if (collection == SchoolCollection.ASIGNACIONES_LECTOR) {
                requireReference(SchoolCollection.DISPOSITIVOS, data, "idDispositivo");
            }
        }

        private void checkAttendanceDevices(Action action, Optional<Map<String, Object>> previous,
                                            Map<String, Object> data) {
            if (action == Action.CREATE) {
                if (!context.actorId().equals(data.get("idDispositivo")) || data.get("idDispositivoSalida") != null) {
                    throw new SchoolAccessDeniedException();
                }
                return;
            }
            var entry = previous.orElseThrow(SchoolAccessDeniedException::new);
            if (!context.actorId().equals(data.get("idDispositivoSalida"))
                    || !Objects.equals(entry.get("idDispositivo"), data.get("idDispositivo"))
                    || !Objects.equals(entry.get("idAlumno"), data.get("idAlumno"))
                    || !Objects.equals(entry.get("idGrupo"), data.get("idGrupo"))
                    || !Objects.equals(entry.get("fechaHoraEntrada"), data.get("fechaHoraEntrada"))
                    || !Objects.equals(entry.get("idAutorizacionEntrada"), data.get("idAutorizacionEntrada"))) {
                throw new SchoolAccessDeniedException();
            }
            requireReference(SchoolCollection.DISPOSITIVOS, data, "idDispositivoSalida");
        }

        private void verifyOptionalReference(SchoolCollection related, Map<String, Object> data, String key) {
            if (data.get(key) != null) {
                requireReference(related, data, key);
            }
        }

        private Map<String, Object> requireReference(SchoolCollection related, Map<String, Object> data, String key) {
            String id = string(data, key);
            if (id == null) {
                throw new SchoolAccessDeniedException();
            }
            return read(document(related, id)).orElseThrow(SchoolAccessDeniedException::new);
        }

        private static void rejectExternalValues(Object value) {
            if (value instanceof DocumentReference) {
                throw new IllegalArgumentException("Las referencias deben usar un identificador escolar local.");
            }
            if (value instanceof Map<?, ?> map) {
                if (map.containsKey("escuelaId") || map.containsKey("idEscuela")) {
                    throw new IllegalArgumentException("El ámbito escolar se obtiene del contexto autorizado.");
                }
                map.values().forEach(Session::rejectExternalValues);
            } else if (value instanceof Iterable<?> values) {
                values.forEach(Session::rejectExternalValues);
            } else if (value instanceof Object[] array) {
                for (Object item : array) {
                    rejectExternalValues(item);
                }
            } else if (value != null && !(value instanceof String) && !(value instanceof Boolean)
                    && !(value instanceof Number) && !(value instanceof com.google.cloud.Timestamp)
                    && !(value instanceof java.util.Date) && !(value instanceof byte[])) {
                throw new IllegalArgumentException("Valor de documento no permitido.");
            }
        }

        private interface Filter {
            boolean test(String id, Map<String, Object> data);
        }

        private Map<String, Map<String, Object>> search(CollectionReference collection, Query query, Filter filter) {
            var result = new LinkedHashMap<String, Map<String, Object>>();
            for (DocumentSnapshot snapshot : SchoolAccess.await(tx.get(query)).getDocuments()) {
                if (!pending.containsKey(snapshot.getReference()) && filter.test(snapshot.getId(), snapshot.getData())) {
                    result.put(snapshot.getId(), copy(snapshot.getData()));
                }
            }
            for (var entry : pending.entrySet()) {
                var ref = entry.getKey();
                Mutation mutation = entry.getValue();
                if (ref.getParent().equals(collection) && mutation.action() != Action.DELETE
                        && filter.test(ref.getId(), mutation.data())) {
                    result.put(ref.getId(), copy(mutation.data()));
                }
            }
            return Collections.unmodifiableMap(result);
        }

        private Optional<Map<String, Object>> read(DocumentReference ref) {
            var changed = pending.get(ref);
            if (changed != null) {
                return changed.action() == Action.DELETE ? Optional.empty() : Optional.of(copy(changed.data()));
            }
            var snapshot = SchoolAccess.await(tx.get(ref));
            return snapshot.exists() ? Optional.of(copy(snapshot.getData())) : Optional.empty();
        }

        private static Map<String, Object> copy(Map<String, Object> data) {
            var snapshot = new LinkedHashMap<String, Object>();
            data.forEach((key, value) -> snapshot.put(key, copyValue(value)));
            return Collections.unmodifiableMap(snapshot);
        }

        private static Object copyValue(Object value) {
            if (value instanceof Map<?, ?> map) {
                var snapshot = new LinkedHashMap<String, Object>();
                map.forEach((key, element) -> {
                    if (!(key instanceof String field)) {
                        throw new IllegalArgumentException("Nombre de campo no permitido.");
                    }
                    snapshot.put(field, copyValue(element));
                });
                return Collections.unmodifiableMap(snapshot);
            }
            if (value instanceof Iterable<?> values) {
                var snapshot = new ArrayList<>();
                values.forEach(element -> snapshot.add(copyValue(element)));
                return Collections.unmodifiableList(snapshot);
            }
            if (value instanceof Object[] array) {
                var snapshot = new ArrayList<>(array.length);
                for (Object element : array) {
                    snapshot.add(copyValue(element));
                }
                return Collections.unmodifiableList(snapshot);
            }
            if (value instanceof Date date) {
                return new Date(date.getTime());
            }
            if (value instanceof byte[] bytes) {
                return bytes.clone();
            }
            return value;
        }

        private void stage(DocumentReference ref, Action action, Map<String, Object> data) {
            var previous = pending.get(ref);
            if (previous != null && previous.action() == Action.CREATE) {
                if (action == Action.DELETE) {
                    pending.remove(ref);
                    return;
                }
                action = Action.CREATE;
            }
            pending.put(ref, new Mutation(action, copy(data)));
        }

        private void flush() {
            pending.forEach((ref, mutation) -> {
                switch (mutation.action()) {
                    case CREATE -> tx.create(ref, mutation.data());
                    case SET -> tx.set(ref, mutation.data());
                    case DELETE -> tx.delete(ref);
                }
            });
        }

        private void checkOpen() {
            if (!open) {
                throw new IllegalStateException("La sesión escolar ya terminó.");
            }
        }

        private CollectionReference collection(SchoolCollection collection) {
            return school.collection(collection.path());
        }

        private DocumentReference document(SchoolCollection collection, String id) {
            return collection(collection).document(SchoolPrincipal.documentId(id));
        }

        private static String string(Map<String, Object> data, String field) {
            return data.get(field) instanceof String value ? value : null;
        }
    }
}
