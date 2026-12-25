package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Password;
import software.ulpgc.chess.architecture.model.PasswordHash;
import software.ulpgc.chess.architecture.ports.out.PasswordHasher;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class Pbkdf2PasswordHasher implements PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private final SecureRandom random = new SecureRandom();
    private final int iterations;

    public Pbkdf2PasswordHasher(int iterations) {
        this.iterations = iterations;
    }

    @Override
    public PasswordHash hash(Password password) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return new PasswordHash(iterations + ":" + encode(salt) + ":" + encode(derive(password, salt, iterations)));
    }

    @Override
    public boolean matches(Password password, PasswordHash hash) {
        String[] fields = hash.value().split(":");
        byte[] derived = derive(password, decode(fields[1]), Integer.parseInt(fields[0]));
        return MessageDigest.isEqual(decode(fields[2]), derived);
    }

    private byte[] derive(Password password, byte[] salt, int iterations) {
        try {
            PBEKeySpec specification = new PBEKeySpec(password.value().toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(specification).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password could not be derived", e);
        }
    }

    private String encode(byte[] value) {
        return Base64.getEncoder().encodeToString(value);
    }

    private byte[] decode(String value) {
        return Base64.getDecoder().decode(value);
    }
}
