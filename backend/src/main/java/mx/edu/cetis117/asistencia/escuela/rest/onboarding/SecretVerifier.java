package mx.edu.cetis117.asistencia.escuela.rest.onboarding;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class SecretVerifier {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();

    private SecretVerifier() {}

    static String newRandomValue(int size) {
        byte[] bytes = new byte[size];
        RANDOM.nextBytes(bytes);
        return BASE64.encodeToString(bytes);
    }

    static String encode(String secret) {
        String salt = newRandomValue(16);
        return salt + "." + BASE64.encodeToString(derive(secret, salt));
    }

    static boolean matches(String secret, String verifier) {
        if (secret == null || verifier == null) {
            return false;
        }
        String[] pieces = verifier.split("\\.", -1);
        if (pieces.length != 2 || pieces[0].length() != 22 || pieces[1].length() != 43) {
            return false;
        }
        try {
            byte[] actual = derive(secret, pieces[0]);
            return MessageDigest.isEqual(actual, Base64.getUrlDecoder().decode(pieces[1]));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    static String sessionKey(String raw) {
        try {
            return BASE64.encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo verificar la sesión.", ex);
        }
    }

    private static byte[] derive(String secret, String salt) {
        char[] chars = secret.toCharArray();
        PBEKeySpec input = new PBEKeySpec(chars, Base64.getUrlDecoder().decode(salt), ITERATIONS, 256);
        Arrays.fill(chars, '\0');
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(input).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo verificar la credencial.", ex);
        } finally {
            input.clearPassword();
        }
    }
}
