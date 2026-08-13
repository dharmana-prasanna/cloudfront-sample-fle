package com.example.fle.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fle")
public class FleProperties {

    /**
     * Must match the CloudFront FLE profile "Provider name".
     */
    private String providerName = "PaymentProvider";

    /**
     * Must match the CloudFront public key "Key name".
     */
    private String keyName = "PaymentPublicKey";

    /**
     * file | ssm
     */
    private String keySource = "file";

    private String privateKeyPath = "keys/private_key_pkcs8.pem";

    private String ssmParameterName = "/cloudfront/fle/payment/private-key";

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getKeyName() {
        return keyName;
    }

    public void setKeyName(String keyName) {
        this.keyName = keyName;
    }

    public String getKeySource() {
        return keySource;
    }

    public void setKeySource(String keySource) {
        this.keySource = keySource;
    }

    public String getPrivateKeyPath() {
        return privateKeyPath;
    }

    public void setPrivateKeyPath(String privateKeyPath) {
        this.privateKeyPath = privateKeyPath;
    }

    public String getSsmParameterName() {
        return ssmParameterName;
    }

    public void setSsmParameterName(String ssmParameterName) {
        this.ssmParameterName = ssmParameterName;
    }
}
