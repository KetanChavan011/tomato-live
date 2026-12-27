package com.tomato.service;

import com.tomato.entity.Customer;
import com.tomato.entity.Order;
import com.tomato.entity.Rider;
import com.tomato.repository.CustomerRepository;
import com.tomato.repository.OrderRepository;
import com.tomato.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EtaService {

    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;
    private final CustomerRepository customerRepository;

    public int calculateEta(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        Rider rider = riderRepository.findById(order.getAssignedRiderId())
                .orElseThrow(() -> new RuntimeException("Rider not found"));

        Customer customer = customerRepository.findById(order.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        double distance = calculateDistance(
                rider.getLatitude(), rider.getLongitude(),
                customer.getLatitude(), customer.getLongitude()
        );

        // Average speed: 25 km/hour
        return (int) Math.ceil((distance / 25.0) * 60);
    }

    private double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        double earthRadius = 6371;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadius * c;
    }
}
