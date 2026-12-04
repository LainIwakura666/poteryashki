package org.yasha.notification.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.common.event.MatchingFoundEvent;
import org.yasha.common.event.PetAdResolvedEvent;
import org.yasha.notification.entity.ProcessedEvent;
import org.yasha.notification.repository.ProcessedEventRepository;
import org.yasha.notification.service.NotificationService;

@Component
@RequiredArgsConstructor
@Slf4j
public class MatchingFoundListener {

    private final NotificationService notificationService;
    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(topics = "matching.found", groupId = "notification-group")
    @Transactional
    public void onMatchingFound(MatchingFoundEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            log.debug("Duplicate matching.found event {}", event.eventId());
            return;
        }
        notificationService.createMatchingNotification(event);
        processedEventRepository.save(new ProcessedEvent(event.eventId()));
        log.info("Matching notification sent to {}", event.recipientUserId());
    }

    @KafkaListener(topics = "pet.ad.resolved", groupId = "notification-group")
    @Transactional
    public void onPetAdResolved(PetAdResolvedEvent event) {
        if (processedEventRepository.existsById(event.eventId())) return;
        notificationService.createResolvedNotification(event);
        processedEventRepository.save(new ProcessedEvent(event.eventId()));
    }
}