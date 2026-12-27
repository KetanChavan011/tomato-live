package com.tomato.controller;

import com.tomato.dto.RiderOfferResponse;
import com.tomato.dto.RiderOffersResponse;
import com.tomato.dto.UpdateRiderLocationRequest;
import com.tomato.entity.Rider;
import com.tomato.service.DispatchService;
import com.tomato.service.RiderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders")
@RequiredArgsConstructor
public class RiderController {

    private final RiderService riderService;
    private final DispatchService dispatchService;

    @PostMapping("/{id}/location")
    public Rider updateLocation(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRiderLocationRequest request) {

        return riderService.updateLocation(id, request);
    }

    @GetMapping("/{id}/offers")
    public RiderOffersResponse getOffers(@PathVariable Long id) {
        return dispatchService.getRiderOffers(id);
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @ResponseStatus(HttpStatus.OK)
    public void acceptOffer(
            @PathVariable Long id,
            @PathVariable Long offerId) {

        dispatchService.acceptOffer(id, offerId);
    }
}