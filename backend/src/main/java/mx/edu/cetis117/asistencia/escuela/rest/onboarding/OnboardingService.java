package mx.edu.cetis117.asistencia.escuela.rest.onboarding;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.DocumentSnapshot;
import mx.edu.cetis117.asistencia.config.FirestoreCollections;
import com.google.cloud.firestore.Transaction;
import mx.edu.cetis117.asistencia.escuela.SchoolPermissionDeniedException;
import mx.edu.cetis117.asistencia.escuela.SchoolPrincipal;
import mx.edu.cetis117.asistencia.escuela.SchoolAttendanceTimeline;
import mx.edu.cetis117.asistencia.escuela.rest.auth.InvalidSchoolCredentialException;
import mx.edu.cetis117.asistencia.escuela.rest.auth.SchoolCredentialVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@Service
public final class OnboardingService implements SchoolCredentialVerifier {
    public static final String TOKEN_PREFIX = "cae2_";
    private static final String GLOBAL_UID = "cae-plataforma-interna";
    private static final String GLOBAL = "PLATAFORMA";
    private static final String SUPER = "SUPERUSUARIO";
    private static final String ADMIN = "ADMINISTRADOR";
    private static final long SESSION_SECONDS = 1800;
    private static final long ATTEMPT_WINDOW_SECONDS = 300;
    private static final int MAX_ATTEMPTS = 8;
    private static final String DUMMY_VERIFIER = SecretVerifier.encode(SecretVerifier.newRandomValue(32));

    private final Firestore firestore;
    private final String rootUsername;
    private final String rootPassword;
    private final String rootGeneration;
    private final boolean localDemo;
    private final boolean localEnvironment;
    private final boolean localCloudPlatform;
    private final SystemAccessCodes codes;

    public OnboardingService(Firestore firestore,
            @Value("${CAE_PLATFORM_USERNAME:plataforma}") String rootUsername,
            @Value("${CAE_PLATFORM_PASSWORD:}") String rootPassword,
            @Value("${cae.firestore.local:false}") boolean local,
            @Value("${server.address:}") String address,
            @Value("${cae.platform.local-cloud-demo:false}") boolean localCloudDemoAllowed,
            SystemAccessCodes codes) {
        this.firestore = firestore;
        this.codes = codes;
        this.rootUsername = username(rootUsername);
        this.localEnvironment = local && "127.0.0.1".equals(address);
        this.localCloudPlatform = !local && localCloudDemoAllowed && "127.0.0.1".equals(address);
        this.rootPassword = localEnvironment ? rootPassword : "";
        this.localDemo = "0000".equals(this.rootPassword);
        if (!this.rootPassword.isEmpty() && !validPassword(this.rootPassword) && !localDemo) {
            throw new IllegalStateException("CAE_PLATFORM_PASSWORD requiere una clave de al menos 12 caracteres.");
        }
        this.rootGeneration = this.rootPassword.isEmpty() ? ""
                : SecretVerifier.encode(this.rootUsername + "|" + this.rootPassword);
    }

    public SessionResult signIn(String rawUsername, String password) {
        if (rawUsername == null || !SystemAccessCodes.valid(password)) {
            throw invalid();
        }
        final String login;
        try {
            login = username(rawUsername);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }

        Identity identity;
        if (login.equals(rootUsername)) {
            if (rootGeneration.isEmpty()) {
                throw invalid();
            }
            reserveLoginAttempt(login);
            if (!SecretVerifier.matches(rootUsername + "|" + password, rootGeneration)) {
                throw invalid();
            }
            identity = new Identity(GLOBAL_UID, GLOBAL, null, "Configuración de sistema", false, "", 0, null);
        } else {
            var canonical = await(users().document(login).get());
            if (canonical.exists()) {
                reserveLoginAttempt(login);
                identity = await(firestore.runTransaction(tx -> {
                    var current = tx.get(canonical.getReference()).get();
                    if (!SystemAccessCodes.matches(current, password)) throw invalid();
                    return canonicalIdentity(tx, current);
                }));
            } else {
                var credential = await(firestore.collection("credencialesEscolares").document(login).get());
                String verifier = credential.getString("verificador");
                if (verifier != null) {
                    reserveLoginAttempt(login);
                }
                if (!SecretVerifier.matches(password, verifier == null ? DUMMY_VERIFIER : verifier) || verifier == null) {
                    throw invalid();
                }
                String uid = credential.getString("uid");
                if (uid == null) {
                    throw invalid();
                }
                identity = await(firestore.runTransaction(tx -> schoolIdentity(tx, uid)));
            }
        }
        await(attemptDocument(login).delete());
        return issue(identity);
    }

    public SessionResult signInByCode(String code) {
        if (!SystemAccessCodes.valid(code)) {
            throw invalid();
        }
        if (localDemo && "0000".equals(code)) {
            return signIn(rootUsername, code);
        }
        if (localCloudPlatform && "0000".equals(code)) {
            var account = users().document(
                    mx.edu.cetis117.asistencia.config.FirestoreCollections.PLATAFORMA_LOCAL_ID);
            String limiterKey = "codigo:" + account.getId();
            reserveLoginAttempt(limiterKey);
            Identity identity = await(firestore.runTransaction(tx -> {
                var current = tx.get(account).get();
                if (!isLocalCloudPlatform(current)
                        || !SystemAccessCodes.matchesVerifier(current, code)) {
                    throw invalid();
                }
                return canonicalIdentity(tx, current);
            }));
            await(attemptDocument(limiterKey).delete());
            return issue(identity);
        }
        var account = await(firestore.runTransaction(tx -> codes.find(tx, code)));
        if (account == null) throw invalid();
        boolean privileged = Boolean.TRUE.equals(account.getBoolean("EsSuperUsuario"));
        String school = account.getString("escuelaId");
        if (!privileged && (school == null || school.isBlank())) {
            throw invalid();
        }
        String limiterKey = "codigo:" + account.getId();
        reserveLoginAttempt(limiterKey);
        Identity identity = await(firestore.runTransaction(tx -> {
            var current = tx.get(account.getReference()).get();
            if (!credentialGeneration(account).equals(credentialGeneration(current))) {
                throw new SchoolPermissionDeniedException();
            }
            return canonicalIdentity(tx, current);
        }));
        await(attemptDocument(limiterKey).delete());
        return issue(identity);
    }

    private SessionResult issue(Identity identity) {
        String token = TOKEN_PREFIX + SecretVerifier.newRandomValue(32);
        Instant deadline = Instant.now().plusSeconds(SESSION_SECONDS);
        var session = firestore.collection("sesionesEscolares").document(SecretVerifier.sessionKey(token));
        String generation = !identity.canonical() && GLOBAL_UID.equals(identity.uid()) ? rootGeneration : identity.generation();
        await(session.create(Map.of(
                "uid", identity.uid(),
                "vence", Timestamp.ofTimeSecondsAndNanos(deadline.getEpochSecond(), deadline.getNano()),
                "generacion", generation,
                "canonica", identity.canonical(),
                "escuelaId", identity.school() == null ? "" : identity.school(),
                "versionEscuela", identity.schoolVersion())));
        return new SessionResult(token, identity.role(), identity.school(), identity.name(), identity.schoolName());
    }

    @Override
    public SchoolPrincipal verify(String token) {
        Identity identity = await(firestore.runTransaction(tx -> currentIdentity(tx, token)));
        if (GLOBAL.equals(identity.role())) {
            throw new SchoolPermissionDeniedException();
        }
        return SchoolPrincipal.personaVerificada(identity.uid());
    }

    public TutorPortal tutorPortal(String code, String remoteAddress) {
        if (code == null || !code.matches("[0-9]{6}")) throw invalid();
        String limiterKey = "portal-tutor:" + remoteAddress;
        reserveLoginAttempt(limiterKey, 30);
        TutorPortal portal = await(firestore.runTransaction(tx -> {
            var reservation = codes.tutorReservation(tx, code);
            if (reservation == null || !reservation.exists()) throw invalid();
            String schoolId = reservation.getString("escuelaId");
            String studentId = reservation.getString("idAlumno");
            if (!validDocumentId(schoolId) || !validDocumentId(studentId)) throw invalid();
            var school = firestore.collection("escuelas").document(schoolId);
            var student = school.collection("alumnos").document(studentId);
            var documents = tx.getAll(school, student).get();
            var institution = documents.get(0);
            var alumno = documents.get(1);
            String stored = alumno.getString("codigoTutorHash");
            if (!Boolean.TRUE.equals(institution.getBoolean("activo"))
                    || !Boolean.TRUE.equals(alumno.getBoolean("activo")) || !code.equals(stored)) {
                throw new SchoolPermissionDeniedException();
            }
            if (!tx.get(firestore.collection(FirestoreCollections.ALUMNOS)
                    .whereEqualTo("codigoTutorHash", code).limit(1)).get().isEmpty()) {
                throw new SchoolPermissionDeniedException();
            }

            String groupId = alumno.getString("idGrupo");
            String groupName = null;
            var schedules = new java.util.LinkedHashMap<String, TutorSchedule>();
            if (validDocumentId(groupId)) {
                var group = school.collection("grupos").document(groupId);
                var groupData = tx.get(group).get();
                if (Boolean.TRUE.equals(groupData.getBoolean("activo"))) {
                    groupName = groupData.getString("nombre");
                    for (var schedule : tx.get(group.collection("horarios")).get().getDocuments()) {
                        schedules.put(schedule.getId(), new TutorSchedule(
                                schedule.getString("horaEntrada"), schedule.getString("horaSalida")));
                    }
                }
            }
            var records = new java.util.LinkedHashMap<String, TutorRecord>();
            for (var record : tx.get(school.collection("registros").whereEqualTo("idAlumno", studentId))
                    .get().getDocuments()) {
                records.put(record.getId(), new TutorRecord(record.getString("fechaEscolar"),
                        isoDate(record.get("fechaHoraEntrada")), isoDate(record.get("fechaHoraSalida")),
                        record.getString("estado"), Boolean.TRUE.equals(record.getBoolean("retardo")),
                        null, null, null, null));
            }
            String timezone = institution.getString("zonaHoraria");
            var zone = timezone == null ? ZoneId.of("America/Mexico_City") : ZoneId.of(timezone);
            SchoolAttendanceTimeline.listar(tx, school, studentId, groupId, zone)
                    .forEach((id, event) -> records.put(id, new TutorRecord(event.fechaEscolar(), null, null,
                            event.estado(), false, event.tipoHorarioAutorizacion(), event.horaEntradaLimite(),
                            event.motivo(), event.severidad())));
            Object contact = alumno.get("tutor");
            String tutorName = contact instanceof Map<?, ?> fields && fields.get("nombre") instanceof String name
                    ? name : null;
            return new TutorPortal(studentId, alumno.getString("nombre"), groupId, groupName,
                    tutorName, zone.getId(), records, schedules);
        }, com.google.cloud.firestore.TransactionOptions.createReadOnlyOptionsBuilder().build()));
        var limiter = attemptDocument(limiterKey);
        await(firestore.runTransaction(tx -> {
            var current = tx.get(limiter).get();
            var attempts = current.getLong("intentos");
            if (attempts != null && attempts > 0) tx.update(limiter, "intentos", attempts - 1);
            return null;
        }));
        return portal;
    }

    private static boolean validDocumentId(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{1,128}");
    }

    private static String isoDate(Object value) {
        var time = instante(value);
        return time == null ? null : time.toString();
    }

    private static Instant instante(Object value) {
        if (value instanceof Timestamp time) {
            return Instant.ofEpochSecond(time.getSeconds(), time.getNanos());
        }
        return value instanceof java.util.Date time ? time.toInstant() : null;
    }

    public record TutorRecord(String fechaEscolar, String fechaHoraEntrada, String fechaHoraSalida,
                              String estado, boolean retardo, String tipoHorarioAutorizacion,
                              String horaEntradaLimite, String motivo, String severidad) {}
    public record TutorSchedule(String horaEntrada, String horaSalida) {}
    public record TutorPortal(String idAlumno, String nombreCompleto, String idGrupo, String nombreGrupo,
                              String nombreTutor, String zonaHoraria, Map<String, TutorRecord> registros,
                              Map<String, TutorSchedule> horarios) {}

    public void signOut(String authorization) {
        String token = bearer(authorization);
        await(firestore.collection("sesionesEscolares").document(SecretVerifier.sessionKey(token)).delete());
    }

    public CodigoEmitido createSchool(String authorization, CreateSchool fields) {
        String token = bearer(authorization);
        // Authenticate before accepting or hashing fields from a privileged request.
        Identity platform = await(firestore.runTransaction(tx -> currentIdentity(tx, token)));
        requirePlatform(platform);
        String school = schoolId(fields.escuelaId());
        String name = requiredText(fields.nombre());
        String zone = timezone(fields.zonaHoraria());
        String login = "super-" + java.util.UUID.randomUUID();
        String personName = requiredText(fields.nombreUsuario());
        String uid = login;

        return await(firestore.runTransaction(tx -> {
            requirePlatform(currentIdentity(tx, token));
            var document = firestore.collection("escuelas").document(school);
            if (tx.get(document).get().exists()) {
                throw conflict();
            }
            var issued = createAccount(tx, uid, school, SUPER, login, personName, null);
            tx.create(document, Map.of("nombre", name, "zonaHoraria", zone, "activo", true));
            return issued;
        }));
    }

    public List<SchoolSummary> listSchools(String authorization) {
        String token = bearer(authorization);
        return await(firestore.runTransaction(tx -> {
            requirePlatform(currentIdentity(tx, token));
            var schools = tx.get(firestore.collection("escuelas")).get().getDocuments();
            return schools.stream().map(doc -> new SchoolSummary(doc.getId(), doc.getString("nombre"),
                    doc.getString("zonaHoraria"), Boolean.TRUE.equals(doc.getBoolean("activo"))))
                    .sorted(java.util.Comparator.comparing(SchoolSummary::escuelaId)).toList();
        }));
    }

    public List<SystemUserSummary> listSystemUsers(String authorization) {
        String token = bearer(authorization);
        return await(firestore.runTransaction(tx -> {
            Identity actor = currentIdentity(tx, token);
            com.google.cloud.firestore.Query query = users();
            if (!GLOBAL.equals(actor.role())) {
                if (actor.school() == null || (!SUPER.equals(actor.role()) && !ADMIN.equals(actor.role()))) {
                    throw new SchoolPermissionDeniedException();
                }
                query = query.whereEqualTo("escuelaId", actor.school());
            }
            return tx.get(query).get().getDocuments().stream()
                    .map(doc -> new SystemUserSummary(
                            java.util.Objects.toString(doc.getString("idUsuario"), doc.getId()),
                            doc.getString("nombre"), doc.getString("rol"), doc.getString("escuelaId"),
                            Boolean.TRUE.equals(doc.getBoolean("activo")),
                            Boolean.TRUE.equals(doc.getBoolean("EsSuperUsuario")),
                            canManageSystemUser(actor, doc) ? doc.getId() : null, doc.getString("tituloPuesto"),
                            actor.uid().equals(doc.getId())))
                    .sorted(java.util.Comparator.comparing(SystemUserSummary::idUsuario))
                    .toList();
        }));
    }

    public void updateSystemUser(String authorization, String documentId, SystemUserUpdate input) {
        String token = bearer(authorization);
        await(firestore.runTransaction(tx -> {
            Identity actor = currentIdentity(tx, token);
            boolean platform = GLOBAL.equals(actor.role());
            if (!platform && !isSchoolAdministrator(actor)) throw new SchoolPermissionDeniedException();
            if (documentId.isBlank() || documentId.equals(".") || documentId.equals("..")
                    || documentId.contains("/") || documentId.contains("\\") || input.activo() == null) {
                throw new OnboardingValidationException("Los datos del usuario no son válidos.");
            }
            var reference = users().document(documentId);
            var target = tx.get(reference).get();
            if (!target.exists() || !canManageSystemUser(actor, target)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            if (actor.uid().equals(documentId) && !input.activo()) {
                throw new OnboardingValidationException("No puedes desactivar tu propia cuenta.");
            }
            var changes = new java.util.LinkedHashMap<String, Object>();
            changes.put("nombre", requiredText(input.nombre()));
            if (platform && input.rol() != null && !input.rol().isBlank()) changes.put("rol", requiredText(input.rol()));
            changes.put("tituloPuesto", input.tituloPuesto() == null || input.tituloPuesto().isBlank()
                    ? "" : requiredText(input.tituloPuesto()));
            changes.put("activo", input.activo());
            changes.put("fechaActualizacion", Timestamp.now());
            String hash = codes.applySystemCode(tx, target, actor.uid(), input.renovacionId());
            if (hash != null) changes.put("codigoHash", hash);
            tx.update(reference, changes);
            return null;
        }));
    }

    public SystemAccessCodes.RenovacionCodigo prepareSystemCode(String authorization, String documentId) {
        String token = bearer(authorization);
        return await(firestore.runTransaction(tx -> {
            Identity actor = currentIdentity(tx, token);
            if (!GLOBAL.equals(actor.role()) && !isSchoolAdministrator(actor)) throw new SchoolPermissionDeniedException();
            if (!validDocumentId(documentId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            var target = tx.get(users().document(documentId)).get();
            if (!target.exists() || !canManageSystemUser(actor, target)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return codes.prepareSystemCode(tx, target, actor.uid());
        }));
    }

    private static boolean isSchoolAdministrator(Identity actor) {
        return actor.school() != null && (ADMIN.equals(actor.role()) || SUPER.equals(actor.role()));
    }

    private static boolean canManageSystemUser(Identity actor, DocumentSnapshot target) {
        return GLOBAL.equals(actor.role()) || (isSchoolAdministrator(actor)
                && actor.school().equals(target.getString("escuelaId"))
                && !Boolean.TRUE.equals(target.getBoolean("EsSuperUsuario"))
                && !Boolean.TRUE.equals(target.getBoolean("accesoSoloLocal"))
                && ("SYSADMIN".equalsIgnoreCase(target.getString("rol"))
                    || ADMIN.equalsIgnoreCase(target.getString("rol"))));
    }

    public void updateSchool(String authorization, String id, SchoolUpdate update) {
        String token = bearer(authorization);
        await(firestore.runTransaction(tx -> {
            requirePlatform(currentIdentity(tx, token));
            String schoolId = schoolId(id);
            String name = requiredText(update.nombre());
            String timeZone = timezone(update.zonaHoraria());
            if (update.activo() == null) {
                throw new IllegalArgumentException("El estado de la escuela es obligatorio.");
            }
            var school = firestore.collection("escuelas").document(schoolId);
            var current = tx.get(school).get();
            if (!current.exists()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            long accessVersion = schoolVersion(current);
            if (!update.activo().equals(current.getBoolean("activo"))) {
                accessVersion++;
            }
            tx.update(school, Map.of("nombre", name, "zonaHoraria", timeZone,
                    "activo", update.activo(), "versionAcceso", accessVersion));
            return null;
        }));
    }

    private static long schoolVersion(DocumentSnapshot document) {
        return schoolVersion(document, "versionAcceso");
    }

    private static long schoolVersion(DocumentSnapshot document, String field) {
        Long version = document.getLong(field);
        return version == null ? 0 : version;
    }

    public CodigoEmitido createAdministrator(String authorization, String school, CreateAdmin fields) {
        return createAdministrator(authorization, school, fields, false);
    }

    public CodigoEmitido createPlatformAdministrator(String authorization, String school, CreateAdmin fields) {
        return createAdministrator(authorization, schoolId(school), fields, true);
    }

    private CodigoEmitido createAdministrator(String authorization, String school, CreateAdmin fields, boolean platform) {
        String token = bearer(authorization);
        Identity administrator = await(firestore.runTransaction(tx -> currentIdentity(tx, token)));
        if (platform) requirePlatform(administrator);
        else requireSchoolAdministrator(administrator, school);
        String login = fields.usuario() == null || fields.usuario().isBlank()
                ? "admin-" + java.util.UUID.randomUUID() : newUsername(fields.usuario());
        String name = requiredText(fields.nombre());
        String uid = login;

        return await(firestore.runTransaction(tx -> {
            Identity actor = currentIdentity(tx, token);
            if (platform) {
                requirePlatform(actor);
                var institution = tx.get(firestore.collection("escuelas").document(school)).get();
                if (!institution.exists()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                if (!Boolean.TRUE.equals(institution.getBoolean("activo"))) {
                    throw new OnboardingValidationException("Activa la escuela antes de crear un administrador.");
                }
            } else requireSchoolAdministrator(actor, school);
            return createAccount(tx, uid, school, ADMIN, login, name, fields.tituloPuesto());
        }));
    }

    public List<PlatformAdministrator> listPlatformAdministrators(String authorization, String school) {
        String token = bearer(authorization);
        String id = schoolId(school);
        return await(firestore.runTransaction(tx -> {
            requirePlatform(currentIdentity(tx, token));
            if (!tx.get(firestore.collection("escuelas").document(id)).get().exists()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return tx.get(users().whereEqualTo("escuelaId", id)).get().getDocuments().stream()
                    .filter(user -> isRemovableAdministrator(user, id))
                    .map(user -> new PlatformAdministrator(user.getId(), user.getString("nombre"),
                            Boolean.TRUE.equals(user.getBoolean("activo"))))
                    .sorted(java.util.Comparator.comparing(PlatformAdministrator::idUsuario)).toList();
        }));
    }

    public void deletePlatformAdministrator(String authorization, String school, String userId) {
        String token = bearer(authorization);
        String id = schoolId(school);
        if (!validDocumentId(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        await(firestore.runTransaction(tx -> {
            requirePlatform(currentIdentity(tx, token));
            var schoolRef = firestore.collection("escuelas").document(id);
            var userRef = users().document(userId);
            var docs = tx.getAll(schoolRef, userRef).get();
            if (!docs.get(0).exists() || !isRemovableAdministrator(docs.get(1), id)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            codes.discardPreparedSystemCode(tx, docs.get(1));
            tx.delete(userRef);
            tx.delete(schoolRef.collection("membresias").document(userId));
            return null;
        }));
    }

    private static boolean isRemovableAdministrator(DocumentSnapshot user, String school) {
        return user.exists() && school.equals(user.getString("escuelaId"))
                && !Boolean.TRUE.equals(user.getBoolean("EsSuperUsuario"))
                && !Boolean.TRUE.equals(user.getBoolean("accesoSoloLocal"))
                && ("SYSADMIN".equalsIgnoreCase(user.getString("rol")) || ADMIN.equalsIgnoreCase(user.getString("rol")));
    }

    public record PlatformAdministrator(String idUsuario, String nombre, boolean activo) {}

    private com.google.cloud.firestore.DocumentReference attemptDocument(String login) {
        return firestore.collection("limitesAccesoEscolar").document(SecretVerifier.sessionKey(login));
    }

    private void reserveLoginAttempt(String login) {
        reserveLoginAttempt(login, MAX_ATTEMPTS);
    }

    private void reserveLoginAttempt(String login, int maxAttempts) {
        var reference = attemptDocument(login);
        await(firestore.runTransaction(tx -> {
            var previous = tx.get(reference).get();
            Timestamp now = Timestamp.now();
            Timestamp expires = previous.getTimestamp("vence");
            Long count = previous.getLong("intentos");
            boolean active = expires != null && expires.compareTo(now) > 0;
            long attempts = active && count != null ? count : 0L;
            if (attempts >= maxAttempts) {
                if (maxAttempts == MAX_ATTEMPTS) throw invalid();
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
            }
            Timestamp deadline = active ? expires
                    : Timestamp.ofTimeSecondsAndNanos(now.getSeconds() + ATTEMPT_WINDOW_SECONDS, now.getNanos());
            tx.set(reference, Map.of("intentos", attempts + 1, "vence", deadline));
            return null;
        }));
    }

    private com.google.cloud.firestore.CollectionReference users() {
        return firestore.collection(FirestoreCollections.USUARIOS_SISTEMA);
    }

    private CodigoEmitido createAccount(Transaction tx, String uid, String school, String role,
            String login, String name, String title) throws Exception {
        var canonical = users().document(uid);
        if (tx.get(canonical).get().exists()
                || tx.get(users().whereEqualTo("idUsuario", uid).limit(1)).get().size() > 0
                || tx.get(firestore.collection("credencialesEscolares").document(login)).get().exists()) {
            throw conflict();
        }
        var schoolDoc = firestore.collection("escuelas").document(school);
        String code = codes.issueSystemCode(tx, uid, null);
        tx.create(canonical, Map.of(
                "idUsuario", uid, "usuario", login, "escuelaId", school, "activo", true, "nombre", name,
                "EsSuperUsuario", SUPER.equals(role), "rol", "SYSADMIN",
                "codigoHash", SystemAccessCodes.encode(code), "tituloPuesto", title == null || title.isBlank() ? "" : requiredText(title)));
        tx.create(schoolDoc.collection("membresias").document(uid),
                Map.of("uid", uid, "activo", true, "rol", role, "nombre", name,
                        "permisos", List.of("IMPORTAR", "EXPORTAR")));
        return new CodigoEmitido(uid, code);
    }

    public record CodigoEmitido(String idUsuario, String codigoGenerado) {}

    private Identity canonicalIdentity(Transaction tx, DocumentSnapshot account) throws Exception {
        if (!Boolean.TRUE.equals(account.getBoolean("activo"))) {
            throw new SchoolPermissionDeniedException();
        }
        if ((Boolean.TRUE.equals(account.getBoolean("accesoSoloLocal"))
                || mx.edu.cetis117.asistencia.config.FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(account.getId()))
                && !isLocalCloudPlatform(account)) {
            throw new SchoolPermissionDeniedException();
        }
        boolean elevated = Boolean.TRUE.equals(account.getBoolean("EsSuperUsuario"));
        String school = account.getString("escuelaId");
        String name = account.getString("nombre");
        if (school == null || school.isBlank()) {
            if (!elevated) {
                throw new SchoolPermissionDeniedException();
            }
            return new Identity(account.getId(), GLOBAL, null, name, true, credentialGeneration(account), 0, null);
        }
        var schoolDoc = firestore.collection("escuelas").document(schoolId(school));
        var documents = tx.getAll(schoolDoc, schoolDoc.collection("membresias").document(account.getId())).get();
        var schoolState = documents.get(0);
        if (!Boolean.TRUE.equals(schoolState.getBoolean("activo"))) {
            throw new SchoolPermissionDeniedException();
        }
        var member = documents.get(1);
        if (member.exists() && !Boolean.TRUE.equals(member.getBoolean("activo"))) {
            throw new SchoolPermissionDeniedException();
        }
        return new Identity(account.getId(), elevated ? SUPER : ADMIN, school, name, true,
                credentialGeneration(account), schoolVersion(schoolState),
                member.exists() ? java.util.Objects.requireNonNullElse(schoolState.getString("nombre"), school) : null);
    }

    private boolean isLocalCloudPlatform(DocumentSnapshot account) {
        return localCloudPlatform
                && mx.edu.cetis117.asistencia.config.FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(account.getId())
                && Boolean.TRUE.equals(account.getBoolean("accesoSoloLocal"));
    }

    private static String credentialGeneration(DocumentSnapshot document) {
        String credential = SystemAccessCodes.stored(document);
        return SecretVerifier.sessionKey(credential == null ? "" : credential);
    }

    private Identity currentIdentity(Transaction tx, String token) throws Exception {
        if (!token.matches("cae2_[A-Za-z0-9_-]{43}")) {
            throw invalid();
        }
        var session = tx.get(firestore.collection("sesionesEscolares")
                .document(SecretVerifier.sessionKey(token))).get();
        Timestamp expires = session.getTimestamp("vence");
        String uid = session.getString("uid");
        if (uid == null || expires == null || Instant.ofEpochSecond(expires.getSeconds(), expires.getNanos())
                .isBefore(Instant.now())) {
            throw invalid();
        }
        if (GLOBAL_UID.equals(uid) && !Boolean.TRUE.equals(session.getBoolean("canonica"))) {
            if (rootGeneration.isEmpty() || !SecretVerifier.matches(rootUsername + "|" + rootPassword, session.getString("generacion"))) {
                throw invalid();
            }
            return new Identity(GLOBAL_UID, GLOBAL, null, "Configuración de sistema", false, "", 0, null);
        }
        var canonical = tx.get(users().document(uid)).get();
        if (canonical.exists() || Boolean.TRUE.equals(session.getBoolean("canonica"))) {
            Identity identity = canonicalIdentity(tx, canonical);
            String school = identity.school() == null ? "" : identity.school();
            if (!identity.generation().equals(session.getString("generacion"))
                    || !school.equals(session.getString("escuelaId"))
                    || identity.schoolVersion() != schoolVersion(session, "versionEscuela")) {
                throw invalid();
            }
            return identity;
        }
        return schoolIdentity(tx, uid);
    }

    private Identity schoolIdentity(Transaction tx, String uid) throws Exception {
        var account = tx.get(firestore.collection("cuentas").document(uid)).get();
        String school = account.getString("escuelaId");
        var schoolDoc = school == null ? null : firestore.collection("escuelas").document(school);
        if (!Boolean.TRUE.equals(account.getBoolean("activo")) || schoolDoc == null
                || !Boolean.TRUE.equals(tx.get(schoolDoc).get().getBoolean("activo"))) {
            throw invalid();
        }
        var membership = tx.get(schoolDoc.collection("membresias").document(uid)).get();
        String role = membership.getString("rol");
        if (!Boolean.TRUE.equals(membership.getBoolean("activo")) || (!SUPER.equals(role) && !ADMIN.equals(role))) {
            throw invalid();
        }
        return new Identity(uid, role, school, account.getString("nombre"), false, "", 0, null);
    }

    private static void requirePlatform(Identity identity) {
        if (!GLOBAL.equals(identity.role())) {
            throw new SchoolPermissionDeniedException();
        }
    }

    private static void requireSchoolAdministrator(Identity identity, String school) {
        if (!isSchoolAdministrator(identity) || !school.equals(identity.school())) {
            throw new SchoolPermissionDeniedException();
        }
    }

    private String newUsername(String value) {
        String login = username(value);
        if (rootUsername.equals(login) || GLOBAL_UID.equals(login)) {
            throw conflict();
        }
        return login;
    }

    private static String username(String value) {
        String login = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (!login.matches("[a-z0-9][a-z0-9._-]{2,63}")) {
            throw new OnboardingValidationException("El usuario debe tener de 3 a 64 caracteres. Usa letras sin acentos, números, puntos, guiones o guiones bajos.");
        }
        return login;
    }

    private static String schoolId(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_-]{1,63}")) {
            throw new OnboardingValidationException("El identificador de escuela debe tener de 2 a 64 caracteres. Usa letras sin acentos, números, guiones o guiones bajos.");
        }
        return value;
    }

    private static String requiredText(String value) {
        if (value == null || value.isBlank() || value.length() > 120) {
            throw new OnboardingValidationException("Completa el nombre de la escuela y el nombre del usuario. Cada nombre admite hasta 120 caracteres.");
        }
        return value.strip();
    }

    private static String timezone(String value) {
        try {
            return ZoneId.of(requiredText(value)).getId();
        } catch (DateTimeException ex) {
            throw new OnboardingValidationException("Selecciona una zona horaria válida, como America/Mexico_City.");
        }
    }

    private static boolean validPassword(String password) {
        return password != null && !password.isBlank() && password.length() >= 12 && password.length() <= 128;
    }

    private static String bearer(String authorization) {
        if (authorization == null || authorization.length() != 55
                || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw invalid();
        }
        String token = authorization.substring(7);
        if (!token.matches("cae2_[A-Za-z0-9_-]{43}")) {
            throw invalid();
        }
        return token;
    }

    private static InvalidSchoolCredentialException invalid() {
        return new InvalidSchoolCredentialException();
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT);
    }

    private static <T> T await(ApiFuture<T> operation) {
        try {
            return operation.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operación escolar interrumpida.", ex);
        } catch (ExecutionException ex) {
            for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof InvalidSchoolCredentialException invalid) throw invalid;
                if (cause instanceof SchoolPermissionDeniedException denied) throw denied;
                if (cause instanceof OnboardingValidationException validation) throw validation;
                if (cause instanceof ResponseStatusException status) throw status;
            }
            throw new IllegalStateException("No se pudo completar la operación escolar.", ex);
        }
    }

    private record Identity(String uid, String role, String school, String name, boolean canonical, String generation, long schoolVersion, String schoolName) {}
    public record SessionResult(String token, String rol, String escuelaId, String nombre, String nombreEscuela) {}
    public record SystemUserSummary(String idUsuario, String nombre, String rol, String escuelaId,
                                    boolean activo, boolean esSuperUsuario, String documentoId, String tituloPuesto,
                                    boolean propia) {}
    public record SystemUserUpdate(String nombre, String rol, String tituloPuesto, Boolean activo, String clave,
                                   String renovacionId) {}
    public record CreateSchool(String escuelaId, String nombre, String zonaHoraria,
                               String clave, String nombreUsuario) {}
    public record CreateAdmin(String usuario, String clave, String nombre, String tituloPuesto) {}
    public record SchoolSummary(String escuelaId, String nombre, String zonaHoraria, boolean activo) {}
    public record SchoolUpdate(String nombre, String zonaHoraria, Boolean activo) {}
}
