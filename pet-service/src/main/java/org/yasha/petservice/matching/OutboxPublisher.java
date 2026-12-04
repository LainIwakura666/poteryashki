package org.yasha.petservice.matching;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.petservice.entity.OutboxEvent;
import org.yasha.petservice.repository.OutboxRepository;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void publish() {
        List<OutboxEvent> events = repository.findUnprocessed(50);
        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send(event.getEventType(), event.getPayload()).get();
                event.setProcessedAt(OffsetDateTime.now());
                repository.save(event);
            } catch (Exception e) {
                log.error("Kafka publish failed for event {}", event.getId(), e);
                // не помечаем processed — повторим на следующем тике
                return;
            }
        }
    }
}
