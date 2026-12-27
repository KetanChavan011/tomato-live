package com.tomato.service;

import com.tomato.entity.OfferStatus;
import com.tomato.entity.RiderOffer;
import com.tomato.repository.RiderOfferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferExpiryService {

    private final RiderOfferRepository offerRepository;
    private final DispatchQueueService dispatchQueueService;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void expireOffers() {

        List<RiderOffer> expiredOffers =
                offerRepository.findByStatusAndExpiresAtBefore(
                        OfferStatus.PENDING,
                        LocalDateTime.now()
                );

        for (RiderOffer offer : expiredOffers) {

            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);

            // Requeue the order for the next rider.
            dispatchQueueService.enqueue(offer.getOrderId());
        }
    }
}