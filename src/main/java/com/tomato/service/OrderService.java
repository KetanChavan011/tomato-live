package com.tomato.service;

import com.tomato.dto.CreateOrderRequest;
import com.tomato.entity.Order;
import com.tomato.entity.OrderStatus;
import com.tomato.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final DispatchQueueService dispatchQueueService;
    private final TrackingService trackingService;

    public Order createOrder(CreateOrderRequest request, String idempotencyKey) {

        Optional<Order> existingOrder =
                orderRepository.findByIdempotencyKey(idempotencyKey);

        if (existingOrder.isPresent()) {
            Order previousOrder = existingOrder.get();

            boolean sameRequest =
                    previousOrder.getCustomerId().equals(request.getCustomerId())
                            && previousOrder.getRestaurantId().equals(request.getRestaurantId())
                            && previousOrder.getTotal().compareTo(request.getTotal()) == 0;

            if (!sameRequest) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with different request data"
                );
            }

            return previousOrder;
        }

        Order order = new Order();
        order.setCustomerId(request.getCustomerId());
        order.setRestaurantId(request.getRestaurantId());
        order.setTotal(request.getTotal());
        order.setStatus(OrderStatus.PLACED);
        order.setCreatedAt(LocalDateTime.now());
        order.setIdempotencyKey(idempotencyKey);

        try {
            return orderRepository.saveAndFlush(order);

        } catch (DataIntegrityViolationException exception) {

            Optional<Order> duplicateOrder =
                    orderRepository.findByIdempotencyKey(idempotencyKey);

            if (duplicateOrder.isPresent()) {
                Order previousOrder = duplicateOrder.get();

                boolean sameRequest =
                        previousOrder.getCustomerId().equals(request.getCustomerId())
                                && previousOrder.getRestaurantId().equals(request.getRestaurantId())
                                && previousOrder.getTotal().compareTo(request.getTotal()) == 0;

                if (sameRequest) {
                    return previousOrder;
                }

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with different request data"
                );
            }

            throw exception;
        }
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"
                ));
    }

    @Transactional
    public Order updateOrderStatus(Long id, OrderStatus newStatus) {

        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"
                ));

        OrderStatus currentStatus = order.getStatus();

        boolean validTransition = switch (currentStatus) {
            case PLACED ->
                    newStatus == OrderStatus.ACCEPTED
                            || newStatus == OrderStatus.CANCELLED;

            case ACCEPTED ->
                    newStatus == OrderStatus.READY
                            || newStatus == OrderStatus.CANCELLED;

            case READY ->
                    newStatus == OrderStatus.PICKED_UP;

            case PICKED_UP ->
                    newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status transition"
            );
        }

        order.setStatus(newStatus);

        Order savedOrder = orderRepository.save(order);

        // Notify customers about the status change.
        trackingService.sendUpdate(
                id,
                "ORDER_STATUS",
                savedOrder
        );

        // IMPORTANT:
        // Do not dispatch riders inside the HTTP request.
        // Only enqueue the order for background processing.
        if (newStatus == OrderStatus.READY) {
            dispatchQueueService.enqueue(id);
        }

        return savedOrder;
    }
}