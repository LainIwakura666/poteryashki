package org.yasha.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yasha.notification.entity.NotificationPreference;

import java.util.UUID;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {}