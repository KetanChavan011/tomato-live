
package com.tomato.service;

import com.tomato.dto.PaymentWebhookRequest;
import com.tomato.entity.Order;
import com.tomato.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class PaymentWebhookService {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    @Value("${payment.webhook.secret}")
    private String secret;

    @Transactional
    public void processWebhook(String signature, String rawBody) {

        verifySignature(signature, rawBody);

        try {
            PaymentWebhookRequest request =
                    objectMapper.readValue(rawBody, PaymentWebhookRequest.class);

            if (!"payment.succeeded".equals(request.getType())) {
                throw new RuntimeException("Unsupported payment event");
            }

            if (request.getData() == null ||
                    request.getData().getOrderId() == null ||
                    request.getData().getAmount() == null) {
                throw new RuntimeException("Invalid payment data");
            }

            Order order = orderRepository.findById(
                    request.getData().getOrderId()
            ).orElseThrow(() ->
                    new RuntimeException("Order not found")
            );

            // Prevent duplicate payment processing
            if (order.getPaymentEventId() != null) {

                if (order.getPaymentEventId().equals(request.getId())) {
                    return;
                }

                throw new RuntimeException(
                        "Order already has a payment event"
                );
            }

            // Verify payment amount
            if (order.getTotal().compareTo(
                    request.getData().getAmount()) != 0) {
                throw new RuntimeException("Payment amount mismatch");
            }

            order.setPaymentStatus("PAID");
            order.setPaymentEventId(request.getId());

            orderRepository.save(order);

        } catch (Exception e) {
            throw new RuntimeException("Payment processing failed", e);
        }
    }

    private void verifySignature(String signature, String rawBody) {

        try {
            String[] parts = signature.split(",");

            if (parts.length != 2 ||
                    !parts[0].startsWith("t=") ||
                    !parts[1].startsWith("v1=")) {
                throw new RuntimeException("Invalid signature format");
            }

            String timestamp = parts[0].substring(2);
            String receivedSignature = parts[1].substring(3);

            long requestTime = Long.parseLong(timestamp);

            if (Math.abs(
                    Instant.now().getEpochSecond() - requestTime
            ) > 300) {
                throw new RuntimeException("Webhook timestamp expired");
            }

            String signedPayload = timestamp + "." + rawBody;

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));

            byte[] calculated = mac.doFinal(
                    signedPayload.getBytes(StandardCharsets.UTF_8)
            );

            byte[] received = HexFormat.of().parseHex(receivedSignature);

            if (!MessageDigest.isEqual(calculated, received)) {
                throw new RuntimeException("Invalid webhook signature");
            }

        } catch (Exception e) {
            throw new RuntimeException("Webhook verification failed", e);
        }
    }
}
