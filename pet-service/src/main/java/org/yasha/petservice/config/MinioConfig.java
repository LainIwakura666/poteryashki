package org.yasha.petservice.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MinioConfig {

    private final MinioProperties properties;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();
    }

    @Bean
    public MinioClient minioPresignClient() {
        String signEndpoint = (properties.getPublicUrl() != null && !properties.getPublicUrl().isBlank())
                ? properties.getPublicUrl() : properties.getEndpoint();
        return MinioClient.builder()
                .endpoint(signEndpoint)
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();
    }
}