package com.example.fle.crypto;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/**
 * Parses PKCS#8 PEM private keys produced by:
 * openssl pkcs8 -topk8 -nocrypt -in private_key.pem -out private_key_pkcs8.pem
 */
public final class PemKeyParser {

    private PemKeyParser() {
    }

    public static PrivateKey parsePkcs8PrivateKey(String pem) {
        String body = strip(pem, "PRIVATE KEY");
        byte[] der = Base64.getDecoder().decode(body);
        try {
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to parse PKCS#8 RSA private key", e);
        }
    }

    public static PublicKey publicKeyFromPrivate(PrivateKey privateKey) {
        if (!(privateKey instanceof RSAPrivateCrtKey crt)) {
            throw new IllegalArgumentException("Private key must be RSA CRT to derive the public key");
        }
        try {
            RSAPublicKeySpec spec = new RSAPublicKeySpec(crt.getModulus(), crt.getPublicExponent());
            return KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to derive RSA public key", e);
        }
    }

    private static String strip(String pem, String type) {
        return pem.replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "")
                .replaceAll("\\s", "");
    }
}
