package com.example.fle.payment;

import com.example.fle.crypto.FleDecryptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Only component allowed to decrypt FLE ciphertext. Private key lives here
 * (file for local demo, SSM SecureString + KMS in AWS).
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final FleDecryptor fleDecryptor;
    private final CardProcessor cardProcessor;

    public PaymentService(FleDecryptor fleDecryptor, CardProcessor cardProcessor) {
        this.fleDecryptor = fleDecryptor;
        this.cardProcessor = cardProcessor;
    }

    public PaymentResult charge(String orderId, String total, String creditCardCiphertext) {
        String pan = fleDecryptor.decrypt(creditCardCiphertext);
        String status = cardProcessor.authorize(orderId, pan);
        String masked = mask(pan);
        log.info("Charged order {} total {} pan {}", orderId, total, masked);
        return new PaymentResult(orderId, status, masked);
    }

    static String mask(String pan) {
        String digits = pan.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return "****";
        }
        return "****-****-****-" + digits.substring(digits.length() - 4);
    }
}
