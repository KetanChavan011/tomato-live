package com.tomato.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DispatchQueueWorker {

    private final DispatchQueueProcessor queueProcessor;

    @Scheduled(fixedDelay = 1000)
    public void processQueue() {

        // Process up to 20 jobs per polling cycle.
        for (int i = 0; i < 20; i++) {

            boolean processed = queueProcessor.processNext();

            if (!processed) {
                break;
            }
        }
    }
}