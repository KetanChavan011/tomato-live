package com.tomato.repository;

import com.tomato.entity.RiderOffer;
import com.tomato.entity.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RiderOfferRepository
        extends JpaRepository<RiderOffer, Long> {

    List<RiderOffer> findByRiderIdAndStatus(
            Long riderId,
            OfferStatus status
    );

    Optional<RiderOffer> findByIdAndRiderId(
            Long id,
            Long riderId
    );

    List<RiderOffer> findByOrderId(Long orderId);

    List<RiderOffer> findByRiderIdAndStatusAndExpiresAtAfter(
            Long riderId,
            OfferStatus status,
            LocalDateTime now
    );

    List<RiderOffer> findByStatusAndExpiresAtBefore(
            OfferStatus status,
            LocalDateTime time
    );

    boolean existsByOrderIdAndRiderId(Long orderId, Long riderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM RiderOffer o WHERE o.id = :id AND o.riderId = :riderId")
    Optional<RiderOffer> findByIdAndRiderIdForUpdate(
            @Param("id") Long id,
            @Param("riderId") Long riderId
    );
}
