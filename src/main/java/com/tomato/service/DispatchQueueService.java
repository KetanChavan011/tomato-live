package com.tomato.service;

import com.tomato.entity.DispatchQueueItem;
import com.tomato.entity.DispatchQueueStatus;
import com.tomato.repository.DispatchQueueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DispatchQueueService {

    private final DispatchQueueRepository queueRepository;

    @Transactional
    public void enqueue(Long orderId) {

        LocalDateTime now = LocalDateTime.now();

        DispatchQueueItem item = queueRepository
                .findByOrderId(orderId)
                .orElseGet(() -> {
                    DispatchQueueItem newItem = new DispatchQueueItem();
                    newItem.setOrderId(orderId);
                    newItem.setCreatedAt(now);
                    return newItem;
                });

        item.setStatus(DispatchQueueStatus.PENDING);
        item.setNextAttemptAt(now);

        queueRepository.save(item);
    }
}