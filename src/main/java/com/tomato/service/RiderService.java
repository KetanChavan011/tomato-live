package com.tomato.service;

import com.tomato.dto.UpdateRiderLocationRequest;
import com.tomato.entity.Rider;
import com.tomato.repository.OrderRepository;
import com.tomato.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import com.tomato.entity.Order;
import com.tomato.service.TrackingService;
import com.tomato.service.EtaService;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RiderService {

    private final RiderRepository riderRepository;
    private final OrderRepository orderRepository;
    private final TrackingService trackingService;
    private final EtaService etaService;

    public Rider updateLocation(Long riderId, UpdateRiderLocationRequest request) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Rider not found"
                ));

        rider.setLatitude(request.getLatitude());
        rider.setLongitude(request.getLongitude());
        rider.setLastLocationUpdate(LocalDateTime.now());

        rider.setAvailable(
                rider.getActiveOrders() < rider.getCapacity()
        );

        Rider savedRider = riderRepository.save(rider);

        Map<String, Object> locationData = Map.of(
                "riderId", savedRider.getId(),
                "latitude", savedRider.getLatitude(),
                "longitude", savedRider.getLongitude()
        );

        List<Order> activeOrders =
                orderRepository.findByAssignedRiderId(riderId);

        for (Order order : activeOrders) {
            trackingService.sendUpdate(
                    order.getId(),
                    "RIDER_LOCATION",
                    locationData
            );

            Integer etaMinutes = etaService.calculateEta(order.getId());

            trackingService.sendUpdate(
                    order.getId(),
                    "ETA_UPDATE",
                    Map.of("etaMinutes", etaMinutes)
            );
        }

        return savedRider;
    }
}