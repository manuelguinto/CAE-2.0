package mx.edu.cetis117.asistencia.escuela.rest.auth;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.edu.cetis117.asistencia.escuela.SchoolPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(name = "cae.auth.local.enabled", havingValue = "true")
public final class LocalSchoolCredentialVerifier implements SchoolCredentialVerifier {
    private static final String ALGORITHM = "HmacSHA256";
    private static final long MAX_LIFETIME = 15 * 60;
    private static final long CLOCK_TOLERANCE = 30;
    private static final Pattern LOOPBACK = Pattern.compile("127[.]0[.]0[.]1:[0-9]{1,5}");
    private static final Set<String> HEADER_FIELDS = Set.of("alg", "typ");
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private final String issuer;
    private final String audience;
    private final SecretKeySpec key;

    public LocalSchoolCredentialVerifier(
            @Value("${cae.auth.local.enabled:false}") boolean enabled,
            @Value("${cae.auth.local.issuer:}") String issuer,
            @Value("${cae.auth.local.audience:}") String audience,
            @Value("${cae.auth.local.secret-base64:}") String secretBase64,
            @Value("${cae.firestore.emulator-host:}") String emulatorHost,
            @Value("${server.address:}") String serverAddress) {
        this.issuer = issuer;
        this.audience = audience;
        this.key = enabled ? localKey(issuer, audience, secretBase64, emulatorHost, serverAddress) : null;
    }

    @Override
    public SchoolPrincipal verify(String token) {
        if (key == null || token == null || token.length() > 8192) {
            throw invalid();
        }
        String[] parts = token.split("[.]", 4);
        if (parts.length != 3) {
            throw invalid();
        }
        try {
            byte[] header = decodeSegment(parts[0]);
            byte[] claims = decodeSegment(parts[1]);
            byte[] signature = decodeSegment(parts[2]);
            if (signature.length != 32 || !MessageDigest.isEqual(signature, sign(parts[0] + "." + parts[1]))) {
                throw invalid();
            }
            validateHeader(JSON.readTree(header));
            return principal(JSON.readTree(claims));
        } catch (IOException | IllegalArgumentException | GeneralSecurityException | mx.edu.cetis117.asistencia.escuela.SchoolAccessDeniedException ex) {
            throw invalid();
        }
    }

    private static SecretKeySpec localKey(String issuer, String audience, String secret,
                                         String emulatorHost, String serverAddress) {
        if (!"127.0.0.1".equals(serverAddress) || emulatorHost == null || !LOOPBACK.matcher(emulatorHost).matches()
                || issuer == null || issuer.isBlank() || audience == null || audience.isBlank() || secret == null) {
            throw new IllegalStateException("La autenticación sintética requiere configuración local completa.");
        }
        int port = Integer.parseInt(emulatorHost.substring(emulatorHost.indexOf(':') + 1));
        if (port < 1 || port > 65535) {
            throw new IllegalStateException("Puerto del emulador local inválido.");
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(secret);
            if (decoded.length >= 32) {
                try {
                    return new SecretKeySpec(decoded, ALGORITHM);
                } finally {
                    java.util.Arrays.fill(decoded, (byte) 0);
                }
            }
        } catch (IllegalArgumentException ignored) {
            // Keep configuration errors independent of key material.
        }
        throw new IllegalStateException("La clave sintética debe codificar al menos 32 bytes en Base64.");
    }

    private byte[] sign(String input) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(ALGORITHM);
        mac.init(key);
        return mac.doFinal(input.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] decodeSegment(String segment) {
        byte[] bytes = Base64.getUrlDecoder().decode(segment);
        if (bytes.length == 0 || !Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).equals(segment)) {
            throw invalid();
        }
        return bytes;
    }

    private static void validateHeader(JsonNode header) {
        if (header == null || !header.isObject() || !"HS256".equals(text(header, "alg"))
                || header.has("typ") && !"JWT".equals(text(header, "typ"))) {
            throw invalid();
        }
        var names = header.fieldNames();
        while (names.hasNext()) {
            if (!HEADER_FIELDS.contains(names.next())) {
                throw invalid();
            }
        }
    }

    private SchoolPrincipal principal(JsonNode claims) {
        if (claims == null || !claims.isObject()
                || !issuer.equals(text(claims, "iss")) || !audience.equals(text(claims, "aud"))) {
            throw invalid();
        }
        long now = Instant.now().getEpochSecond();
        long issued = number(claims, "iat");
        long expires = number(claims, "exp");
        long notBefore = claims.has("nbf") ? number(claims, "nbf") : issued;
        if (issued > now + CLOCK_TOLERANCE || notBefore > now + CLOCK_TOLERANCE || notBefore >= expires
                || expires <= now || expires <= issued || expires - issued > MAX_LIFETIME) {
            throw invalid();
        }
        String actor = text(claims, "sub");
        return switch (text(claims, "tipo")) {
            case "PERSONA" -> {
                if (claims.has("escuelaId") || claims.has("versionCredencial")) {
                    throw invalid();
                }
                yield SchoolPrincipal.personaVerificada(actor);
            }
            case "DISPOSITIVO" -> SchoolPrincipal.dispositivoVerificado(
                    actor, text(claims, "escuelaId"), number(claims, "versionCredencial"));
            default -> throw invalid();
        };
    }

    private static String text(JsonNode record, String field) {
        JsonNode value = record.get(field);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw invalid();
        }
        return value.textValue();
    }

    private static long number(JsonNode record, String field) {
        JsonNode value = record.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 1) {
            throw invalid();
        }
        return value.longValue();
    }

    private static InvalidSchoolCredentialException invalid() {
        return new InvalidSchoolCredentialException();
    }
}
