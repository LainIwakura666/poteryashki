package org.yasha.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.notification.entity.NotificationDelivery;
import org.yasha.notification.repository.NotificationDeliveryRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final NotificationDeliveryRepository deliveryRepository;

    @Transactional
    public void send(UUID notificationId, String to, String subject, String body) {
        NotificationDelivery delivery = NotificationDelivery.pending(notificationId, "EMAIL");
        deliveryRepository.save(delivery);

        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            msg.setFrom("noreply@lostpets.local");
            mailSender.send(msg);
            delivery.setStatus("SENT");
            delivery.setSentAt(OffsetDateTime.now());
            delivery.setAttempts(delivery.getAttempts() + 1);
            log.info("Email sent to {}: {}", to, subject);
        } catch (Exception e) {
            delivery.setStatus("FAILED");
            delivery.setAttempts(delivery.getAttempts() + 1);
            delivery.setLastError(truncate(e.getMessage(), 500));
            log.error("Email send failed to {}: {}", to, e.getMessage());
        }
        deliveryRepository.save(delivery);
    }

    private String truncate(String s, int max) {
        return s != null && s.length() > max ? s.substring(0, max) : s;
    }
}