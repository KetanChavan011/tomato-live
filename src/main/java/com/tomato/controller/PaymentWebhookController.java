package com.tomato.controller;

import com.tomato.service.PaymentWebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentWebhookController {

    private final PaymentWebhookService paymentWebhookService;

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestHeader("X-Signature") String signature,
            @RequestBody String rawBody) {

        paymentWebhookService.processWebhook(signature, rawBody);

        return ResponseEntity.ok("Webhook processed");
    }
}