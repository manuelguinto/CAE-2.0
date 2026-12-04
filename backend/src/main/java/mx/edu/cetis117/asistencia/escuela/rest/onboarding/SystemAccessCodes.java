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

    public void reserve(Transaction tx, String code, String document) throws Exception {
        String fingerprint = fingerprint(code);
        if (fingerprint == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        if (tx.get(reservation(fingerprint)).get().contains("idAlumno")) throw duplicate();
        for (var candidate : candidates(tx, fingerprint).values()) {
            if (!document.equals(candidate.getId()) && matches(candidate, code)) throw duplicate();
        }
        if ("0000".equals(code) && !FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(document)) throw duplicate();
        if (!tx.get(firestore.collection(FirestoreCollections.ALUMNOS)
                .whereEqualTo("codigoTutorHash", code).limit(1)).get().isEmpty()) throw duplicate();
        // Firestore serializes contenders reading and writing this same reservation.
        tx.set(reservation(fingerprint), Map.of("documento", document));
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

    private static ResponseStatusException duplicate() {
        return new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE);
    }
}
