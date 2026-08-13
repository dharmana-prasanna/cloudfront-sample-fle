package com.example.fle.order;

import com.example.fle.payment.PaymentResult;
import com.example.fle.payment.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Intermediate service. It never holds the RSA private key and must not
 * attempt to decrypt credit_card. Logs are safe because the value is ciphertext.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final PaymentService paymentService;

    public OrderService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    public CheckoutAccepted process(String orderId, String total, String creditCardField) {
        log.info("Processed order {}, card: {}", orderId, creditCardField);

        PaymentResult payment = paymentService.charge(orderId, total, creditCardField);
        return new CheckoutAccepted(orderId, total, preview(creditCardField), payment.status());
    }

    private static String preview(String ciphertext) {
        if (ciphertext == null) {
            return "";
        }
        return ciphertext.length() <= 24 ? ciphertext : ciphertext.substring(0, 24) + "...";
    }
}
