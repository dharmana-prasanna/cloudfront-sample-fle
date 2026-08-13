package com.example.fle.config;

import com.example.fle.crypto.FilePrivateKeySource;
import com.example.fle.crypto.FleDecryptor;
import com.example.fle.crypto.PrivateKeySource;
import com.example.fle.crypto.SsmPrivateKeySource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.ssm.SsmClient;

import java.nio.file.Path;
import java.security.PrivateKey;

@Configuration
@EnableConfigurationProperties(FleProperties.class)
public class FleCryptoConfig {

    @Bean
    @ConditionalOnProperty(name = "fle.key-source", havingValue = "file", matchIfMissing = true)
    PrivateKeySource filePrivateKeySource(FleProperties properties) {
        return new FilePrivateKeySource(Path.of(properties.getPrivateKeyPath()));
    }

    @Bean
    @ConditionalOnProperty(name = "fle.key-source", havingValue = "ssm")
    SsmClient ssmClient() {
        return SsmClient.create();
    }

    @Bean
    @ConditionalOnProperty(name = "fle.key-source", havingValue = "ssm")
    PrivateKeySource ssmPrivateKeySource(FleProperties properties, SsmClient ssmClient) {
        return new SsmPrivateKeySource(ssmClient, properties.getSsmParameterName());
    }

    @Bean
    FleDecryptor fleDecryptor(PrivateKeySource privateKeySource, FleProperties properties) {
        PrivateKey privateKey = privateKeySource.load();
        return new FleDecryptor(privateKey, properties.getProviderName(), properties.getKeyName());
    }
}
