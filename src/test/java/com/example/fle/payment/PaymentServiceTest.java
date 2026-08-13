package com.example.fle.payment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentServiceTest {

    @Test
    void maskKeepsLastFourDigitsOnly() {
        assertEquals("****-****-****-4444", PaymentService.mask("4111-2222-3333-4444"));
        assertEquals("****-****-****-0002", PaymentService.mask("4000000000000002"));
    }
}
