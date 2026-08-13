package com.example.fle.local;

import com.example.fle.config.FleProperties;
import com.example.fle.crypto.FleEncryptor;
import com.example.fle.crypto.PrivateKeySource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Local-only helper that mimics CloudFront FLE encryption so /checkout can be
 * tested without a distribution. Disable in every non-local environment.
 */
@RestController
@ConditionalOnProperty(name = "fle.local-simulator", havingValue = "true")
public class LocalEncryptController {

    private final FleEncryptor encryptor;

    public LocalEncryptController(PrivateKeySource privateKeySource, FleProperties properties) {
        this.encryptor = new FleEncryptor(
                privateKeySource.load(),
                properties.getProviderName(),
                properties.getKeyName());
    }

    @PostMapping(value = "/local/encrypt", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public Map<String, String> encrypt(@RequestParam("credit_card") String creditCard) {
        return Map.of("credit_card", encryptor.encrypt(creditCard));
    }
}
