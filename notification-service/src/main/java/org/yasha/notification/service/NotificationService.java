package org.yasha.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.common.event.MatchingFoundEvent;
import org.yasha.common.event.PetAdResolvedEvent;
import org.yasha.notification.client.UserContactClient;
import org.yasha.notification.entity.Notification;
import org.yasha.notification.entity.NotificationPreference;
import org.yasha.notification.repository.NotificationPreferenceRepository;
import org.yasha.notification.repository.NotificationRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final EmailService emailService;
    private final UserContactClient userContactClient;
    private final ObjectMapper objectMapper;

    @Transactional
    public Notification createMatchingNotification(MatchingFoundEvent event) {
        String title = "Нашли похожих питомцев";
        String body = "Найдено " + event.matches().size() + " похожих объявлений";
        String payload = toJson(event);

        Notification n = repository.save(
                new Notification(event.recipientUserId(), "MATCHING_FOUND", title, body, payload));

        // --- отправка email ---
        var prefs = getPreferences(event.recipientUserId());
        if (Boolean.TRUE.equals(prefs.getEmailEnabled())) {
            String email = userContactClient.getEmail(event.recipientUserId());
            if (email != null && !email.isBlank()) {
                emailService.send(n.getId(), email, title, body);
                log.info("Email queued to {} for notification {}", email, n.getId());
            } else {
                log.warn("No email for user {}, in-app only", event.recipientUserId());
            }
        } else {
            log.debug("Email disabled for user {}", event.recipientUserId());
        }
        return n;
    }

    @Transactional
    public Notification createResolvedNotification(PetAdResolvedEvent event) {
        String title = "Питомец найден";
        String body = "Ваше объявление помечено как решённое";

        Notification n = repository.save(new Notification(
                event.authorId(), "AD_RESOLVED", title, body, null));

        var prefs = getPreferences(event.authorId());
        if (Boolean.TRUE.equals(prefs.getEmailEnabled())) {
            String email = userContactClient.getEmail(event.authorId());
            if (email != null && !email.isBlank()) {
                emailService.send(n.getId(), email, title, body);
            }
        }
        return n;
    }

    public Page<Notification> list(UUID userId, Pageable pageable) {
        return repository.findByRecipientIdOrderByCreatedAtDesc(userId, pageable);
    }

    public long unreadCount(UUID userId) {
        return repository.countByRecipientIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        repository.findById(notificationId).ifPresent(n -> {
            if (n.getRecipientId().equals(userId) && n.getReadAt() == null) {
                n.setReadAt(OffsetDateTime.now());
                repository.save(n);
            }
        });
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return repository.markAllReadForUser(userId, OffsetDateTime.now());
    }

    public NotificationPreference getPreferences(UUID userId) {
        return preferenceRepository.findById(userId)
                .orElseGet(() -> {
                    NotificationPreference p = new NotificationPreference();
                    p.setUserId(userId);
                    return p;
                });
    }

    @Transactional
    public NotificationPreference updatePreferences(UUID userId, boolean email, boolean push) {
        NotificationPreference p = getPreferences(userId);
        p.setEmailEnabled(email);
        p.setPushEnabled(push);
        p.setUpdatedAt(OffsetDateTime.now());
        return preferenceRepository.save(p);
    }

    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); }
        catch (JsonProcessingException e) { return null; }
    }
}