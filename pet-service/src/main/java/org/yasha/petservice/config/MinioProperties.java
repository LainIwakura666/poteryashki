package org.yasha.petservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "minio")
@Getter @Setter
public class MinioProperties {
    private String endpoint;
    private String publicUrl;
    private String accessKey;
    private String secretKey;
    private String bucket;
    private int presignPutExpiryMinutes = 15;
    private int presignGetExpiryHours = 1;
}
