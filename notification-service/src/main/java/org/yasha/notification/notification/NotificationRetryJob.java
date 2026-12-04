package org.yasha.notification.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.notification.client.UserContactClient;
import org.yasha.notification.entity.Notification;
import org.yasha.notification.entity.NotificationDelivery;
import org.yasha.notification.repository.NotificationDeliveryRepository;
import org.yasha.notification.repository.NotificationRepository;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationRetryJob {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationRepository notificationRepository;
    private final UserContactClient userContactClient;
    private final JavaMailSender mailSender;

    @Scheduled(fixedDelayString = "PT2M")
    @Transactional
    public void retryFailed() {
        List<NotificationDelivery> retryable = deliveryRepository.findRetryable(MAX_ATTEMPTS);
        if (retryable.isEmpty()) return;

        log.info("Retrying {} failed deliveries", retryable.size());
        for (NotificationDelivery d : retryable) {
            if (!"EMAIL".equals(d.getChannel())) continue;

            Notification n = notificationRepository.findById(d.getNotificationId()).orElse(null);
            if (n == null) {
                d.setStatus("FAILED");
                deliveryRepository.save(d);
                continue;
            }

            String email = userContactClient.getEmail(n.getRecipientId());
            if (email == null) {
                d.setStatus("FAILED");
                d.setLastError("no email available");
                deliveryRepository.save(d);
                continue;
            }

            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(email);
                msg.setSubject(n.getTitle());
                msg.setText(n.getBody());
                msg.setFrom("noreply@lostpets.local");
                mailSender.send(msg);

                d.setStatus("SENT");
                d.setSentAt(OffsetDateTime.now());
                d.setAttempts(d.getAttempts() + 1);
                log.info("Retry OK for notification {}", n.getId());
            } catch (Exception e) {
                d.setAttempts(d.getAttempts() + 1);
                d.setLastError(e.getMessage());
                if (d.getAttempts() >= MAX_ATTEMPTS) {
                    d.setStatus("FAILED");
                }
                log.warn("Retry failed (attempt {}) for {}: {}",
                        d.getAttempts(), n.getId(), e.getMessage());
            }
            deliveryRepository.save(d);
        }
    }
}
