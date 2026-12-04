package org.yasha.auth.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yasha.auth.repository.UserRepository;

import java.util.Map;
import java.util.UUID;

/**
 * Внутренний API. Доступен только из docker-сети (gateway не маршрутизирует /internal/**).
 * Не требует JWT — вызывается только сервисами, не клиентами.
 */
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserRepository userRepository;

    @GetMapping("/{id}/email")
    public Map<String, String> getEmail(@PathVariable UUID id) {
        return userRepository.findById(id)
                .map(u -> Map.of("email", u.getEmail()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"));
    }
}