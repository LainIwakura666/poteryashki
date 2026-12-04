package org.yasha.notification.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationCleanupJob {

    private final JdbcTemplate jdbc;

    @Scheduled(cron = "0 0 3 * * *")   // 03:00 каждый день
    @Transactional
    public void cleanup() {
        int oldNotifications = jdbc.update(
                "DELETE FROM notifications WHERE read_at IS NOT NULL AND read_at < now() - INTERVAL '90 days'");
        int oldDeliveries = jdbc.update(
                "DELETE FROM notification_deliveries WHERE created_at < now() - INTERVAL '30 days'");
        int oldEvents = jdbc.update(
                "DELETE FROM processed_events WHERE processed_at < now() - INTERVAL '30 days'");
        log.info("Cleanup: notifications={}, deliveries={}, processed_events={}",
                oldNotifications, oldDeliveries, oldEvents);
    }
}