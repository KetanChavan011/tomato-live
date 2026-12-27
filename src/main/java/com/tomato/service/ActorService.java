package com.tomato.service;

import com.tomato.dto.CreateActorsRequest;
import com.tomato.dto.CreateActorsResponse;
import com.tomato.entity.Customer;
import com.tomato.entity.Restaurant;
import com.tomato.entity.Rider;
import com.tomato.repository.CustomerRepository;
import com.tomato.repository.RestaurantRepository;
import com.tomato.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.tomato.dto.ActorCredentials;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ActorService {

    private final RiderRepository riderRepository;
    private final RestaurantRepository restaurantRepository;
    private final CustomerRepository customerRepository;
    private final JwtService jwtService;

    public CreateActorsResponse createActors(CreateActorsRequest request) {

        Double latitude = request.getNear().getLat();
        Double longitude = request.getNear().getLng();

        // Create riders
        List<Rider> riders = java.util.stream.IntStream
                .range(0, request.getRiders())
                .mapToObj(i -> {
                    Rider rider = new Rider();
                    rider.setName("Rider " + (i + 1));
                    rider.setLatitude(latitude);
                    rider.setLongitude(longitude);
                    rider.setCapacity(request.getRiderCapacity());
                    rider.setActiveOrders(0);
                    rider.setAvailable(true);
                    rider.setLastLocationUpdate(java.time.LocalDateTime.now());
                    return rider;
                })
                .toList();

        List<Rider> savedRiders = riderRepository.saveAll(riders);

        // Create restaurants
        List<Restaurant> restaurants = java.util.stream.IntStream
                .range(0, request.getRestaurants())
                .mapToObj(i -> {
                    Restaurant restaurant = new Restaurant();
                    restaurant.setName("Restaurant " + (i + 1));
                    restaurant.setLatitude(latitude);
                    restaurant.setLongitude(longitude);
                    return restaurant;
                })
                .toList();

        List<Restaurant> savedRestaurants =
                restaurantRepository.saveAll(restaurants);

        // Create customers
        List<Customer> customers = java.util.stream.IntStream
                .range(0, request.getCustomers())
                .mapToObj(i -> {
                    Customer customer = new Customer();
                    customer.setName("Customer " + (i + 1));
                    customer.setLatitude(request.getNear().getLat());
                    customer.setLongitude(request.getNear().getLng());
                    return customer;
                })
                .toList();

        List<Customer> savedCustomers = customerRepository.saveAll(customers);

        // Prepare response
        // Prepare response
        CreateActorsResponse response = new CreateActorsResponse();

// Generate rider credentials
        List<ActorCredentials> riderCredentials = savedRiders.stream()
                .map(rider -> new ActorCredentials(
                        rider.getId(),
                        jwtService.generateToken(rider.getId(), "RIDER")
                ))
                .toList();

// Generate restaurant credentials
        List<ActorCredentials> restaurantCredentials = savedRestaurants.stream()
                .map(restaurant -> new ActorCredentials(
                        restaurant.getId(),
                        jwtService.generateToken(restaurant.getId(), "RESTAURANT")
                ))
                .toList();

// Generate customer credentials
        List<ActorCredentials> customerCredentials = savedCustomers.stream()
                .map(customer -> new ActorCredentials(
                        customer.getId(),
                        jwtService.generateToken(customer.getId(), "CUSTOMER")
                ))
                .toList();

// Set response
        response.setRiders(riderCredentials);
        response.setRestaurants(restaurantCredentials);
        response.setCustomers(customerCredentials);
        response.setRiderCapacity(request.getRiderCapacity());

        return response;
    }
}
