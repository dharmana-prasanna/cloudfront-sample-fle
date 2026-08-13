package com.example.fle.payment;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal VPC endpoint. Do not expose this on the CloudFront distribution.
 * Only the order service (or a private ALB) should call it.
 */
@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping(value = "/internal/payments", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public PaymentResult charge(
            @RequestParam("id") String orderId,
            @RequestParam("total") String total,
            @RequestParam("credit_card") String creditCardCiphertext) {
        return paymentService.charge(orderId, total, creditCardCiphertext);
    }
}
