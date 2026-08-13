package com.example.fle.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stand-in for a card processor / payment gateway call.
 * Even here, never log the full PAN.
 */
@Component
public class CardProcessor {

    private static final Logger log = LoggerFactory.getLogger(CardProcessor.class);

    public String authorize(String orderId, String pan) {
        String last4 = pan.length() >= 4 ? pan.substring(pan.length() - 4) : pan;
        log.info("Authorizing order {} with PAN ending {}", orderId, last4);
        return "AUTHORIZED";
    }
}
