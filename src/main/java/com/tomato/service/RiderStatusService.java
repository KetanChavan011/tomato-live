package com.tomato.service;

import com.tomato.entity.Rider;
import com.tomato.repository.RiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RiderStatusService {

    private final RiderRepository riderRepository;

    @Scheduled(fixedDelay = 5000)
    public void markOfflineRiders() {

        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(60);

        for (Rider rider : riderRepository.findAll()) {

            if (rider.getLastLocationUpdate() == null ||
                    rider.getLastLocationUpdate().isBefore(cutoff)) {

                rider.setAvailable(false);
                riderRepository.save(rider);
            }
        }
    }
}
