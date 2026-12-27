package com.tomato.repository;

import com.tomato.entity.DispatchQueueItem;
import com.tomato.entity.DispatchQueueStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDateTime;
import java.util.Optional;

public interface DispatchQueueRepository
        extends JpaRepository<DispatchQueueItem, Long> {

    Optional<DispatchQueueItem> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DispatchQueueItem>
    findFirstByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            DispatchQueueStatus status,
            LocalDateTime now
    );
}