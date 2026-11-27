package br.taskapp.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hash de senhas com PBKDF2-HMAC-SHA256 e salt aleatório por usuário.
 * Formato armazenado: pbkdf2$iteracoes$saltBase64$hashBase64 (83 caracteres, cabe em VARCHAR(100)).
 *
 * Uso na linha de comando (gera o hash para o script.sql):
 *   java -cp target/classes br.taskapp.auth.PasswordHasher "minha-senha"
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 120_000;
    private static final int MAX_ITERATIONS = 2_000_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    /** Hash fictício usado quando o usuário não existe, para manter o tempo de resposta equivalente. */
    private static final class Dummy {
        static final String HASH = hash("senha-ficticia-para-equalizar-tempo");
    }

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(key);
    }

    /** @param stored hash gravado no banco; {@code null} quando o usuário não existe. */
    public static boolean verify(String password, String stored) {
        boolean usuarioExiste = stored != null;
        String alvo = usuarioExiste ? stored : Dummy.HASH;
        try {
            String[] p = alvo.split("\\$");
            if (p.length != 4 || !PREFIX.equals(p[0])) {
                return false;
            }
            int iterations = Integer.parseInt(p[1]);
            if (iterations < 1 || iterations > MAX_ITERATIONS) {
                return false;
            }
            byte[] salt = Base64.getDecoder().decode(p[2]);
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            byte[] calculado = derive(password, salt, iterations);
            return MessageDigest.isEqual(esperado, calculado) && usuarioExiste;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponível nesta JVM", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: java -cp target/classes br.taskapp.auth.PasswordHasher \"senha\"");
            System.exit(1);
        }
        System.out.println(hash(args[0]));
    }
}
