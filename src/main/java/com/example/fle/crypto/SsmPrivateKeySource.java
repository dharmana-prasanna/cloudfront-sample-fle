package com.example.fle.crypto;

import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;

import java.security.PrivateKey;

/**
 * Loads a PKCS#8 PEM private key stored as an SSM SecureString (KMS-encrypted at rest).
 */
public class SsmPrivateKeySource implements PrivateKeySource {

    private final SsmClient ssmClient;
    private final String parameterName;

    public SsmPrivateKeySource(SsmClient ssmClient, String parameterName) {
        this.ssmClient = ssmClient;
        this.parameterName = parameterName;
    }

    @Override
    public PrivateKey load() {
        String pem = ssmClient.getParameter(GetParameterRequest.builder()
                        .name(parameterName)
                        .withDecryption(true)
                        .build())
                .parameter()
                .value();
        return PemKeyParser.parsePkcs8PrivateKey(pem);
    }
}
