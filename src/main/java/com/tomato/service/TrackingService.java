package com.tomato.service;

import com.tomato.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final OrderRepository orderRepository;

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>>
            emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Order not found"
            );
        }

        SseEmitter emitter = new SseEmitter(0L);

        emitters.computeIfAbsent(
                orderId, id -> new CopyOnWriteArrayList<>()
        ).add(emitter);

        emitter.onCompletion(() -> removeEmitter(orderId, emitter));
        emitter.onTimeout(() -> removeEmitter(orderId, emitter));
        emitter.onError(error -> removeEmitter(orderId, emitter));

        return emitter;
    }

    private void removeEmitter(Long orderId, SseEmitter emitter) {
        List<SseEmitter> orderEmitters = emitters.get(orderId);

        if (orderEmitters != null) {
            orderEmitters.remove(emitter);
        }
    }

    public void sendUpdate(Long orderId, String eventName, Object data) {

        List<SseEmitter> orderEmitters = emitters.get(orderId);

        if (orderEmitters == null) {
            return;
        }

        for (SseEmitter emitter : orderEmitters) {
            try {
                emitter.send(
                        SseEmitter.event()
                                .name(eventName)
                                .data(data)
                );
            } catch (IOException exception) {
                removeEmitter(orderId, emitter);
            }
        }
    }
}