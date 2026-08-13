package com.example.fle.crypto;

import com.amazonaws.encryptionsdk.AwsCrypto;
import com.amazonaws.encryptionsdk.CommitmentPolicy;
import com.amazonaws.encryptionsdk.CryptoResult;
import com.amazonaws.encryptionsdk.jce.JceMasterKey;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;

/**
 * Decrypts a CloudFront Field-Level Encryption value.
 *
 * CloudFront encrypts with the AWS Encryption SDK using:
 *   algorithm      = RSA/ECB/OAEPWithSHA-256AndMGF1Padding
 *   provider name  = FLE profile "Provider name"
 *   key name       = CloudFront public key "Key name"
 *   ciphertext     = base64(AWS Encryption SDK message)
 *
 * SDK 2.x defaults to requiring key commitment. CloudFront FLE messages
 * predate that, so ForbidEncryptAllowDecrypt is required.
 */
public class FleDecryptor {

    static final String ALGORITHM = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";

    private final AwsCrypto crypto;
    private final JceMasterKey masterKey;

    public FleDecryptor(PrivateKey privateKey, String providerName, String keyName) {
        PublicKey publicKey = PemKeyParser.publicKeyFromPrivate(privateKey);
        this.crypto = AwsCrypto.builder()
                .withCommitmentPolicy(CommitmentPolicy.ForbidEncryptAllowDecrypt)
                .build();
        this.masterKey = JceMasterKey.getInstance(
                publicKey,
                privateKey,
                providerName,
                keyName,
                ALGORITHM);
    }

    public String decrypt(String base64Ciphertext) {
        if (base64Ciphertext == null || base64Ciphertext.isBlank()) {
            throw new IllegalArgumentException("Ciphertext is empty");
        }
        byte[] decoded = Base64.getDecoder().decode(base64Ciphertext);
        CryptoResult<byte[], ?> result = crypto.decryptData(masterKey, decoded);
        return new String(result.getResult(), StandardCharsets.UTF_8);
    }
}
