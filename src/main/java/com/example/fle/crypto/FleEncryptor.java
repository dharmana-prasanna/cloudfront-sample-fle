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
 * Produces ciphertext in the same envelope format CloudFront FLE uses.
 * Use only for local tests. In AWS, CloudFront is the encryption point.
 */
public class FleEncryptor {

    private final AwsCrypto crypto;
    private final JceMasterKey masterKey;

    public FleEncryptor(PrivateKey privateKey, String providerName, String keyName) {
        PublicKey publicKey = PemKeyParser.publicKeyFromPrivate(privateKey);
        this.crypto = AwsCrypto.builder()
                .withCommitmentPolicy(CommitmentPolicy.ForbidEncryptAllowDecrypt)
                .build();
        this.masterKey = JceMasterKey.getInstance(
                publicKey,
                privateKey,
                providerName,
                keyName,
                FleDecryptor.ALGORITHM);
    }

    public String encrypt(String plaintext) {
        CryptoResult<byte[], ?> result = crypto.encryptData(
                masterKey,
                plaintext.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(result.getResult());
    }
}
