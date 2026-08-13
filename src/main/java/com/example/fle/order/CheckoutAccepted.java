package com.example.fle.order;

public record CheckoutAccepted(
        String orderId,
        String total,
        String cardCiphertextPreview,
        String status
) {
}
