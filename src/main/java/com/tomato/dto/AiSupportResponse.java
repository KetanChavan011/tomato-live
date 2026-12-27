package com.tomato.dto;

public record AiSupportResponse(
        Long orderId,
        String delayReason,
        String answer
) {
}
