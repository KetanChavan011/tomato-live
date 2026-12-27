package com.tomato.service;

import com.tomato.dto.RiderOfferResponse;
import com.tomato.dto.RiderOffersResponse;
import com.tomato.entity.*;
import com.tomato.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DispatchService {

    private final RiderRepository riderRepository;
    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final RiderOfferRepository offerRepository;

    @Value("${dispatch.radius-km}")
    private double radiusKm;

    @Transactional
    public RiderOffer dispatchOrder(Long orderId) {

        // Lock the order to prevent simultaneous dispatch operations.
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getAssignedRiderId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Order already assigned");
        }

        LocalDateTime now = LocalDateTime.now();

        // Avoid creating duplicate active offers for the same order.
        List<RiderOffer> existingOffers =
                offerRepository.findByOrderId(orderId);

        for (RiderOffer existingOffer : existingOffers) {
            if (existingOffer.getStatus() == OfferStatus.PENDING
                    && existingOffer.getExpiresAt().isAfter(now)) {
                return existingOffer;
            }
        }

        Restaurant restaurant = restaurantRepository
                .findById(order.getRestaurantId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Restaurant not found"));

        Rider nearestRider = riderRepository.findAll().stream()

                .filter(Rider::isAvailable)

                .filter(rider -> rider.getLastLocationUpdate() != null
                        && rider.getLastLocationUpdate()
                        .isAfter(now.minusSeconds(60)))

                .filter(rider -> rider.getActiveOrders() != null
                        && rider.getCapacity() != null
                        && rider.getActiveOrders() < rider.getCapacity())

                .filter(rider -> !offerRepository.existsByOrderIdAndRiderId(
                        orderId, rider.getId()))

                .filter(rider -> calculateDistance(
                        restaurant.getLatitude(),
                        restaurant.getLongitude(),
                        rider.getLatitude(),
                        rider.getLongitude()
                ) <= radiusKm)

                .min(Comparator.comparingDouble(rider ->
                        calculateDistance(
                                restaurant.getLatitude(),
                                restaurant.getLongitude(),
                                rider.getLatitude(),
                                rider.getLongitude()
                        )
                ))

                .orElse(null);
        if (nearestRider == null) {
            return null;
        }

        RiderOffer offer = new RiderOffer();

        offer.setOrderId(orderId);
        offer.setRiderId(nearestRider.getId());
        offer.setStatus(OfferStatus.PENDING);
        offer.setCreatedAt(now);
        offer.setExpiresAt(now.plusSeconds(30));

        return offerRepository.save(offer);
    }

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        double earthRadius = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return earthRadius * c;
    }

    public RiderOffersResponse getRiderOffers(Long riderId) {

        List<RiderOfferResponse> offers = offerRepository
                .findByRiderIdAndStatusAndExpiresAtAfter(
                        riderId,
                        OfferStatus.PENDING,
                        LocalDateTime.now()
                )
                .stream()
                .map(offer -> new RiderOfferResponse(
                        offer.getId(),
                        offer.getOrderId()
                ))
                .toList();

        return new RiderOffersResponse(offers);
    }

    @Transactional
    public void acceptOffer(Long riderId, Long offerId) {

        // First read the offer to identify its order.
        RiderOffer initialOffer = offerRepository
                .findByIdAndRiderId(offerId, riderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Offer not found"));

        // Lock the order first. All acceptances for this order
        // must wait until the current transaction finishes.
        Order order = orderRepository.findByIdForUpdate(
                        initialOffer.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        // Lock the offer and check its latest database state.
        RiderOffer offer = offerRepository
                .findByIdAndRiderIdForUpdate(offerId, riderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Offer not found"));

        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Offer is no longer pending");
        }

        if (!offer.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Offer has expired");
        }

        if (order.getAssignedRiderId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Order already assigned");
        }

        // Lock the rider to protect capacity across different orders.
        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Rider not found"));

        if (!rider.isAvailable()
                || rider.getActiveOrders() == null
                || rider.getCapacity() == null
                || rider.getActiveOrders() >= rider.getCapacity()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Rider has reached capacity");
        }

        // Perform all assignment changes in the same transaction.
        offer.setStatus(OfferStatus.ACCEPTED);

        order.setAssignedRiderId(riderId);

        rider.setActiveOrders(rider.getActiveOrders() + 1);

        if (rider.getActiveOrders() >= rider.getCapacity()) {
            rider.setAvailable(false);
        }

        offerRepository.save(offer);
        orderRepository.save(order);
        riderRepository.save(rider);
    }
}