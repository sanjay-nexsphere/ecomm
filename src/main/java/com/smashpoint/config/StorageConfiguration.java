package com.smashpoint.config;

import com.smashpoint.common.OracleStorageService;
import com.smashpoint.common.S3StorageService;
import com.smashpoint.common.StorageService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Selects the media storage backend once at startup. Only cloud object storage is
 * supported: {@code s3} (AWS S3 or an S3-compatible service) and {@code oracle}
 * (native Oracle Cloud Infrastructure Object Storage via the OCI Java SDK).
 */
@Configuration
@RequiredArgsConstructor
public class StorageConfiguration {

    private final AppProperties appProperties;

    @Bean
    public StorageService storageService() {
        StorageProperties storage = appProperties.getStorage();
        String provider = storage.getProvider() == null ? ""
                : storage.getProvider().trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "s3" -> new S3StorageService(appProperties);
            case "oracle" -> new OracleStorageService(appProperties);
            default -> throw new IllegalStateException("Unsupported app.storage.provider '" + storage.getProvider()
                    + "'. Set STORAGE_PROVIDER to 's3' (AWS S3 or S3-compatible) or 'oracle' "
                    + "(Oracle Cloud Object Storage). Local disk storage was removed.");
        };
    }
}
