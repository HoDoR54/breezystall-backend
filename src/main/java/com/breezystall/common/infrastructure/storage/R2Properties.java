package com.breezystall.common.infrastructure.storage;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Getter
@Setter
@ConfigurationProperties(prefix = "r2")
public class R2Properties {

    private String accountId;

    private String accessKeyId;

    private String secretAccessKey;

    private String bucketName;

    /**
     * Optional public base URL (custom domain or r2.dev URL) for the bucket.
     * When set, {@code resolveAccessUrl} returns plain public URLs instead of
     * presigned ones.
     */
    private String publicBaseUrl;

    private String region = "auto";
}
