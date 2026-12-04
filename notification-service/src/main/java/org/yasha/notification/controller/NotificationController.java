package org.yasha.notification.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.yasha.notification.entity.NotificationPreference;
import org.yasha.notification.service.NotificationService;
import org.yasha.notification.dto.NotificationResponse;
import org.yasha.notification.dto.PreferencesRequest;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    @GetMapping
    public Page<NotificationResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return service.list(userId, PageRequest.of(page, size)).map(NotificationResponse::from);
    }

    @GetMapping("/unread-count")
    public long unread(Authentication auth) {
        return service.unreadCount(UUID.fromString(auth.getName()));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@PathVariable UUID id, Authentication auth) {
        service.markRead(id, UUID.fromString(auth.getName()));
    }

    @PostMapping("/read-all")
    public Map<String, Integer> readAll(Authentication auth) {
        int updated = service.markAllRead(UUID.fromString(auth.getName()));
        return Map.of("updated", updated);
    }

    @GetMapping("/preferences")
    public NotificationPreference preferences(Authentication auth) {
        return service.getPreferences(UUID.fromString(auth.getName()));
    }

    @PutMapping("/preferences")
    public NotificationPreference update(@RequestBody PreferencesRequest req, Authentication auth) {
        return service.updatePreferences(UUID.fromString(auth.getName()),
                req.emailEnabled(), req.pushEnabled());
    }
}