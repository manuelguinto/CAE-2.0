package mx.edu.cetis117.asistencia.escuela.rest.onboarding;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Transaction;
import mx.edu.cetis117.asistencia.config.FirestoreCollections;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public final class SystemAccessCodes {
    public static final String DUPLICATE = "codigo_en_uso";
    private static final String PREFIX = "pbkdf2:";
    private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();
    private final Firestore firestore;
    private final SecretKeySpec key;

    public SystemAccessCodes(Firestore firestore, @Value("${CAE_CODE_LOOKUP_KEY:}") String lookupKey) {
        this.firestore = firestore;
        if (lookupKey.isBlank()) {
            key = null;
        } else {
            byte[] bytes = Base64.getDecoder().decode(lookupKey.strip());
            if (bytes.length < 32) {
                throw new IllegalStateException("CAE_CODE_LOOKUP_KEY requiere al menos 32 bytes.");
            }
            key = new SecretKeySpec(bytes, "HmacSHA256");
            java.util.Arrays.fill(bytes, (byte) 0);
        }
    }

    private String fingerprint(String code) {
        if (key == null) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(code.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo verificar el código de acceso.", ex);
        }
    }

    private com.google.cloud.firestore.CollectionReference users() {
        return firestore.collection(FirestoreCollections.USUARIOS_SISTEMA);
    }

    public static boolean valid(String code) {
        return code != null && !code.isEmpty();
    }

    public static String encode(String code) {
        if (!valid(code)) throw new OnboardingValidationException("El código de acceso es obligatorio.");
        return PREFIX + SecretVerifier.encode(code);
    }

    private static String text(DocumentSnapshot account, String field) {
        return account.get(field) instanceof String value ? value : null;
    }

    static String stored(DocumentSnapshot account) {
        String hash = text(account, "codigoHash");
        if (indexed(hash) || isLegacyVerifier(hash)) return hash;
        String legacy = text(account, "codigoVerificador");
        return legacy == null ? hash : legacy;
    }

    static boolean indexed(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    static boolean isLegacyVerifier(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{22}\\.[A-Za-z0-9_-]{43}");
    }

    static boolean matchesVerifier(DocumentSnapshot account, String code) {
        String value = stored(account);
        return (indexed(value) || isLegacyVerifier(value)) && matches(account, code);
    }

    static boolean matches(DocumentSnapshot account, String code) {
        String value = stored(account);
        if (indexed(value)) return SecretVerifier.matches(code, value.substring(PREFIX.length()));
        if (isLegacyVerifier(value) || text(account, "codigoVerificador") != null) {
            return SecretVerifier.matches(code, value);
        }
        if (FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(account.getId())
                || Boolean.TRUE.equals(account.get("accesoSoloLocal"))) {
            return false;
        }
        return code.equals(value);
    }

    private com.google.cloud.firestore.DocumentReference reservation(String fingerprint) {
        return firestore.collection("indicesCodigosEscolares").document(fingerprint);
    }

    DocumentSnapshot tutorReservation(Transaction tx, String code) throws Exception {
        String fingerprint = fingerprint(code);
        return fingerprint == null ? null : tx.get(reservation(fingerprint)).get();
    }

    private Map<String, DocumentSnapshot> candidates(Transaction tx, String fingerprint) throws Exception {
        Map<String, DocumentSnapshot> candidates = new LinkedHashMap<>();
        if (fingerprint != null) {
            var index = tx.get(reservation(fingerprint)).get();
            if (index.contains("idAlumno")) return Map.of();
            String document = text(index, "documento");
            if (document == null) document = text(index, "idUsuario");
            if (document != null && !document.isEmpty() && !document.contains("/")) {
                var account = tx.get(users().document(document)).get();
                if (account.exists()) candidates.put(document, account);
            }
        }
        // Transitional accounts may have a salted hash and no usable lookup index.
        for (var account : tx.get(users()).get().getDocuments()) {
            if (!indexed(stored(account))) candidates.putIfAbsent(account.getId(), account);
        }
        return candidates;
    }

    public DocumentSnapshot find(Transaction tx, String code) throws Exception {
        if (!valid(code)) return null;
        DocumentSnapshot match = null;
        for (var candidate : candidates(tx, fingerprint(code)).values()) {
            if (!matches(candidate, code)) continue;
            if (match != null) return null;
            match = candidate;
        }
        return match;
    }

    public java.util.Optional<com.google.cloud.firestore.DocumentReference> availableTutorCode(
            Transaction tx, String code) throws Exception {
        String fingerprint = fingerprint(code);
        if (fingerprint == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        var index = reservation(fingerprint);
        if (tx.get(index).get().exists()
                || candidates(tx, null).values().stream().anyMatch(account -> matches(account, code))
                || !tx.get(firestore.collection(FirestoreCollections.ALUMNOS)
                    .whereEqualTo("codigoTutorHash", code).limit(1)).get().isEmpty()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(index);
    }

    public String issueSystemCode(Transaction tx, String document, DocumentSnapshot previous) throws Exception {
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = String.format(java.util.Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
            var index = availableTutorCode(tx, candidate);
            if (index.isPresent() && (previous == null || !matches(previous, candidate))) {
                tx.create(index.get(), Map.of("documento", document));
                return candidate;
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
    }

    public RenovacionCodigo prepareSystemCode(Transaction tx, DocumentSnapshot target, String actorId) throws Exception {
        if (FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var pending = target.getReference().collection("renovacionesCodigo").document("pendiente");
        var previous = tx.get(pending).get();
        String newCode = issueSystemCode(tx, target.getId(), target);
        String changeId = java.util.UUID.randomUUID().toString();
        String previousIndex = previous.getString("indice");
        if (previousIndex != null) tx.delete(reservation(previousIndex));
        tx.set(pending, Map.of(
                "id", changeId, "actor", actorId, "indice", fingerprint(newCode),
                "hash", encode(newCode), "versionAnterior", version(target),
                "vence", com.google.cloud.Timestamp.ofTimeSecondsAndNanos(
                        java.time.Instant.now().plusSeconds(900).getEpochSecond(), 0)));
        return new RenovacionCodigo(changeId, newCode);
    }

    public String applySystemCode(Transaction tx, DocumentSnapshot target, String actorId, String changeId) throws Exception {
        if (changeId == null || changeId.isBlank()) return null;
        if (FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(target.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var pending = target.getReference().collection("renovacionesCodigo").document("pendiente");
        var value = tx.get(pending).get();
        var expires = value.getTimestamp("vence");
        if (!changeId.equals(value.getString("id")) || !actorId.equals(value.getString("actor"))
                || !version(target).equals(value.getString("versionAnterior"))
                || expires == null || expires.compareTo(com.google.cloud.Timestamp.now()) <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        tx.delete(pending);
        return value.getString("hash");
    }

    void discardPreparedSystemCode(Transaction tx, DocumentSnapshot target) throws Exception {
        var pending = target.getReference().collection("renovacionesCodigo").document("pendiente");
        var value = tx.get(pending).get();
        String index = value.getString("indice");
        if (index != null) tx.delete(reservation(index));
        if (value.exists()) tx.delete(pending);
    }

    private static String version(DocumentSnapshot target) {
        return SecretVerifier.sessionKey(java.util.Objects.toString(stored(target), ""));
    }

    public record RenovacionCodigo(String renovacionId, String codigoGenerado) {}

}
