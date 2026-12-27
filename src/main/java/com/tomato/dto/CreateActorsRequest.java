package com.tomato.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateActorsRequest {

    @Min(0)
    private int riders;

    @Min(0)
    private int restaurants;

    @Min(0)
    private int customers;

    @NotNull
    @Valid
    private Near near;

    @Min(1)
    @JsonProperty("rider_capacity")
    private int riderCapacity;

    @Getter
    @Setter
    public static class Near {

        @NotNull
        private Double lat;

        @NotNull
        private Double lng;
    }
}
