package com.example.fle.payment;

public record PaymentResult(
        String orderId,
        String status,
        String maskedPan
) {
}
