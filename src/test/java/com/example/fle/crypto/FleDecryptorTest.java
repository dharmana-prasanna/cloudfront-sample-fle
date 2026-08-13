package com.example.fle.crypto;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FleDecryptorTest {

    private static final String PROVIDER = "PaymentProvider";
    private static final String KEY_NAME = "PaymentPublicKey";

    private static PrivateKey privateKey;

    @BeforeAll
    static void keys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        privateKey = pair.getPrivate();
    }

    @Test
    void decryptsEnvelopeCiphertextMatchingCloudFrontFormat() {
        FleEncryptor encryptor = new FleEncryptor(privateKey, PROVIDER, KEY_NAME);
        FleDecryptor decryptor = new FleDecryptor(privateKey, PROVIDER, KEY_NAME);

        String ciphertext = encryptor.encrypt("4111-2222-3333-4444");

        assertEquals("4111-2222-3333-4444", decryptor.decrypt(ciphertext));
    }

    @Test
    void rejectsWrongProviderName() {
        String ciphertext = new FleEncryptor(privateKey, PROVIDER, KEY_NAME)
                .encrypt("4111-2222-3333-4444");
        FleDecryptor wrongProvider = new FleDecryptor(privateKey, "OtherProvider", KEY_NAME);

        assertThrows(Exception.class, () -> wrongProvider.decrypt(ciphertext));
    }

    @Test
    void parsesPkcs8PemRoundTrip(@TempDir Path dir) throws Exception {
        String pem = toPkcs8Pem(privateKey);
        Path file = dir.resolve("private_key_pkcs8.pem");
        Files.writeString(file, pem);

        PrivateKey loaded = new FilePrivateKeySource(file).load();
        FleEncryptor encryptor = new FleEncryptor(loaded, PROVIDER, KEY_NAME);
        FleDecryptor decryptor = new FleDecryptor(loaded, PROVIDER, KEY_NAME);

        assertEquals("secret", decryptor.decrypt(encryptor.encrypt("secret")));
    }

    private static String toPkcs8Pem(PrivateKey key) {
        String body = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(key.getEncoded());
        return "-----BEGIN PRIVATE KEY-----\n" + body + "\n-----END PRIVATE KEY-----\n";
    }
}
