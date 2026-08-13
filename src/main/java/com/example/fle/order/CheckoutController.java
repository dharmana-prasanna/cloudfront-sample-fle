package com.example.fle.order;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public origin endpoint behind CloudFront + ALB.
 * Field names must match the FLE profile patterns (case-sensitive).
 *
 * Content-Type must be application/x-www-form-urlencoded.
 * CloudFront FLE does not encrypt application/json bodies.
 */
@RestController
public class CheckoutController {

    private final OrderService orderService;

    public CheckoutController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping(value = "/checkout", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public CheckoutAccepted checkout(
            @RequestParam("id") String orderId,
            @RequestParam("total") String total,
            @RequestParam("credit_card") String creditCard) {
        return orderService.process(orderId, total, creditCard);
    }
}
