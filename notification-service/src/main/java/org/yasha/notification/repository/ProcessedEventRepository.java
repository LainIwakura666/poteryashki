package org.yasha.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yasha.notification.entity.ProcessedEvent;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}