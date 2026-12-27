package com.tomato.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PaymentWebhookRequest {

    private String id;
    private String type;
    private Data data;

    @Getter
    @Setter
    public static class Data {

        @JsonProperty("order_id")
        private Long orderId;

        private BigDecimal amount;
    }
}