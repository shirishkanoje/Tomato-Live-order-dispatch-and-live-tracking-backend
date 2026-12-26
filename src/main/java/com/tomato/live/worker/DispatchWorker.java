package com.tomato.live.worker;

import com.tomato.live.repository.JobRepo;
import com.tomato.live.service.DispatchService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.dispatch.worker-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DispatchWorker {
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_ERROR_LENGTH = 300;
    private final JobRepo jobs;
    private final DispatchService dispatch;

    @Scheduled(fixedDelay = 500)
    public void run() {
        for (var job : jobs.findTop50ByFailedFalseAndNextRunAtBeforeOrderByNextRunAtAsc(Instant.now())) {
            try {
                dispatch.dispatch(job.getOrderId());
            } catch (Exception e) {
                int attempts = job.getAttempts() + 1;
                job.setAttempts(attempts);
                String err = e.getClass().getSimpleName() + ": " + e.getMessage();
                job.setLastError(err.length() > MAX_ERROR_LENGTH ? err.substring(0, MAX_ERROR_LENGTH) : err);
                if (attempts >= MAX_ATTEMPTS) {
                    job.setFailed(true); // Dead-Letter Queue
                    log.error("Order {} moved to DLQ after {} attempts", job.getOrderId(), attempts);
                } else {
                    long backoffSec = (long) Math.pow(2, attempts); // 2s, 4s, 8s, 16s
                    job.setNextRunAt(Instant.now().plusSeconds(backoffSec));
                }
                jobs.save(job);
            }
        }
    }
}