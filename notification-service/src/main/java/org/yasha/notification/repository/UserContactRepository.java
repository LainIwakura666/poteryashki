package org.yasha.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yasha.notification.entity.UserContact;

import java.util.UUID;

public interface UserContactRepository extends JpaRepository<UserContact, UUID> {}