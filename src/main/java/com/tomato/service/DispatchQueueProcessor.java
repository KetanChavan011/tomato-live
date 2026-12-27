package com.tomato.service;

import com.tomato.entity.*;
import com.tomato.repository.DispatchQueueRepository;
import com.tomato.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DispatchQueueProcessor {

    private final DispatchQueueRepository queueRepository;
    private final OrderRepository orderRepository;
    private final DispatchService dispatchService;

    @Transactional
    public boolean processNext() {

        LocalDateTime now = LocalDateTime.now();

        DispatchQueueItem item = queueRepository
                .findFirstByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        DispatchQueueStatus.PENDING,
                        now
                )
                .orElse(null);

        if (item == null) {
            return false;
        }

        Order order = orderRepository.findById(item.getOrderId())
                .orElse(null);

        // Ignore orders that are no longer READY.
        if (order == null || order.getStatus() != OrderStatus.READY) {
            item.setStatus(DispatchQueueStatus.WAITING);
            queueRepository.save(item);
            return true;
        }

        // Order might already have been assigned.
        if (order.getAssignedRiderId() != null) {
            item.setStatus(DispatchQueueStatus.WAITING);
            queueRepository.save(item);
            return true;
        }

        RiderOffer offer = dispatchService.dispatchOrder(item.getOrderId());

        if (offer == null) {
            // No rider available. Retry after 5 seconds.
            item.setStatus(DispatchQueueStatus.PENDING);
            item.setNextAttemptAt(now.plusSeconds(5));
        } else {
            // Offer created. Wait for acceptance or expiry.
            item.setStatus(DispatchQueueStatus.WAITING);
        }

        queueRepository.save(item);

        return true;
    }
}