package com.tomato.controller;

import com.tomato.dto.CreateOrderRequest;
import com.tomato.dto.UpdateOrderStatusRequest;
import com.tomato.entity.Order;
import com.tomato.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.tomato.service.TrackingService;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final TrackingService trackingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {

        return orderService.createOrder(request, idempotencyKey);
    }

    @GetMapping("/{id}")
    public Order getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @PostMapping("/{id}/status")
    public Order updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        return orderService.updateOrderStatus(id, request.getStatus());
    }

    @GetMapping(
            value = "/{id}/track",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public SseEmitter trackOrder(@PathVariable Long id) {
        return trackingService.subscribe(id);
    }
}