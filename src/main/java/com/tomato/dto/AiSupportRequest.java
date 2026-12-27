package com.tomato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AiSupportRequest(
        @NotNull Long orderId,
        @NotBlank String question
) {
}
