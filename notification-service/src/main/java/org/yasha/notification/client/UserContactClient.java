package org.yasha.notification.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.yasha.notification.entity.UserContact;
import org.yasha.notification.repository.UserContactRepository;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserContactClient {

    private final UserContactRepository cacheRepository;
    private final RestClient.Builder restClientBuilder;

    @Value("${services.auth-service.url:http://auth-service:8082}")
    private String authServiceUrl;

    /**
     * Возвращает email пользователя. Сначала кэш в БД, потом HTTP в auth-service.
     * При успехе — сохраняет в кэш.
     */
    public String getEmail(UUID userId) {
        return cacheRepository.findById(userId)
                .map(UserContact::getEmail)
                .orElseGet(() -> fetchAndCache(userId));
    }

    private String fetchAndCache(UUID userId) {
        try {
            var response = restClientBuilder.build()
                    .get()
                    .uri(authServiceUrl + "/internal/users/{id}/email", userId)
                    .retrieve()
                    .body(EmailResponse.class);
            if (response != null && response.email() != null) {
                cacheRepository.save(new UserContact(userId, response.email()));
                return response.email();
            }
        } catch (Exception e) {
            log.warn("Failed to fetch email for user {}: {}", userId, e.getMessage());
        }
        return null;
    }

    public record EmailResponse(String email) {}
}