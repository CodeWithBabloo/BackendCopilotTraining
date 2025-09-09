package com.example.copilottraining.service;
import com.example.copilottraining.model.OutboxEvent;
import com.example.copilottraining.model.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxService {
    private final OutboxEventRepository outboxEventRepository;
    private final MessagingService messagingService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public void saveEventOnFailure(String subject, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            OutboxEvent event = OutboxEvent.builder()
                    .subject(subject)
                    .payload(json)
                    .build();
            outboxEventRepository.save(event);
        } catch (Exception e) {
            // log error
        }
    }

    @Scheduled(fixedDelay = 30000)
    public void retryOutboxEvents() {
        List<OutboxEvent> events = outboxEventRepository.findBySentFalseOrderByCreatedAtAsc();
        for (OutboxEvent event : events) {
            try {
                messagingService.sendUserEvent(event.getSubject(), objectMapper.readValue(event.getPayload(), Map.class));
                event.setSent(true);
                outboxEventRepository.save(event);
            } catch (Exception e) {
                event.setRetryCount(event.getRetryCount() + 1);
                // Exponential backoff: skip if not enough time has passed
                long backoff = (long) Math.pow(2, event.getRetryCount()) * 1000L;
                if (Duration.between(event.getCreatedAt(), java.time.Instant.now()).toMillis() < backoff) {
                    continue;
                }
                outboxEventRepository.save(event);
            }
        }
    }
}
