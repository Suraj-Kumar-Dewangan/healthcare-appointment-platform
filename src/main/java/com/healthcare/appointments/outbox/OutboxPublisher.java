package com.healthcare.appointments.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxRepository repo;
    private final RabbitTemplate rabbit;

    @Value("${app.rabbit.exchange}") private String exchange;

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void drain() {
        List<OutboxEntry> batch = repo.findUnpublished(PageRequest.of(0, 50));
        if (batch.isEmpty()) return;

        for (OutboxEntry e : batch) {
            try {
                rabbit.convertAndSend(exchange, e.getEventType(), e.getPayload());
                e.setPublishedAt(Instant.now());
                repo.save(e);
            } catch (Exception ex) {
                log.warn("Failed to publish outbox entry id={}, will retry next tick", e.getId(), ex);
                // Leave published_at = null so the next tick retries; break to avoid head-of-line blocking on ordered publishing
                break;
            }
        }
    }
}
