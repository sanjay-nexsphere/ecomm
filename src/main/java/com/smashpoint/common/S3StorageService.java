package com.smashpoint.common;

import com.smashpoint.config.AppProperties;
import com.smashpoint.config.StorageProperties;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * S3-backed storage for AWS S3 and S3-compatible services (MinIO, Cloudflare R2, etc.).
 * Set {@code app.storage.provider=s3}; a custom {@code app.storage.endpoint} enables
 * path-style access automatically. Oracle Cloud Object Storage uses
 * {@link OracleStorageService} ({@code app.storage.provider=oracle}) instead. Buckets are
 * expected to be fronted by a CDN.
 */
@Slf4j
public class S3StorageService implements StorageService {

    private static final String DEFAULT_REGION = "ap-south-1";

    private final StorageProperties properties;
    private final S3Client client;

    public S3StorageService(AppProperties appProperties) {
        this.properties = appProperties.getStorage();
        if (properties.getBucket() == null || properties.getBucket().isBlank()) {
            throw new IllegalStateException(
                    "app.storage.bucket must be set when the storage provider is s3.");
        }
        String region = regionName();
        String accessKey = properties.getAccessKey();
        String secretKey = properties.getSecretKey();
        AwsCredentialsProvider credentials = accessKey == null || accessKey.isBlank()
                || secretKey == null || secretKey.isBlank()
                ? DefaultCredentialsProvider.create()
                : StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
        boolean endpointConfigured = properties.getEndpoint() != null
                && !properties.getEndpoint().isBlank();
        boolean pathStyle = properties.isPathStyleAccess() || endpointConfigured;
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(credentials)
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(pathStyle)
                        .build());
        if (endpointConfigured) {
            builder.endpointOverride(URI.create(properties.getEndpoint().trim()));
        }
        this.client = builder.build();
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please choose a file to upload.");
        }
        MediaKind kind = MediaKind.detect(file.getContentType(), file.getOriginalFilename());
        if (kind == null) {
            throw ApiException.badRequest(MediaKind.UNSUPPORTED_MESSAGE);
        }
        String extension = kind.safeExtension(file.getOriginalFilename());
        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = kind.contentTypeFor(extension);
        }
        String key = buildKey(extension);
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(key)
                    .contentType(contentType)
                    .cacheControl("public, max-age=31536000, immutable")
                    .build();
            client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return key;
        } catch (IOException | RuntimeException ex) {
            log.error("S3 upload failed for {}", key, ex);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "UPLOAD_FAILED",
                    "We could not store that file. Please try again.");
        }
    }

    @Override
    public String url(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        String value = storedPath.trim();
        if (isAbsolute(value)) {
            return value;
        }
        return publicBase() + "/" + stripLeadingSlash(value);
    }

    @Override
    public String normalizeKey(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String value = input.trim();
        String cdn = trimTrailingSlash(properties.getCdnUrl());
        if (!cdn.isBlank() && value.startsWith(cdn + "/")) {
            return value.substring(cdn.length() + 1);
        }
        String endpoint = trimTrailingSlash(properties.getEndpoint());
        if (!endpoint.isBlank()) {
            String endpointBucket = endpoint + "/" + properties.getBucket() + "/";
            if (value.startsWith(endpointBucket)) {
                return value.substring(endpointBucket.length());
            }
        }
        String virtualHost = "https://" + properties.getBucket() + ".s3.";
        if (value.startsWith(virtualHost)) {
            int slash = value.indexOf('/', virtualHost.length());
            if (slash > 0) {
                return value.substring(slash + 1);
            }
        }
        return value;
    }

    @Override
    public void delete(String storedPath) {
        String key = normalizeKey(storedPath);
        if (key == null || isAbsolute(key)) {
            return;
        }
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(key)
                    .build());
        } catch (RuntimeException ex) {
            log.warn("Could not delete S3 object {}: {}", key, ex.getMessage());
        }
    }

    @PreDestroy
    public void close() {
        client.close();
    }

    private String publicBase() {
        String cdn = trimTrailingSlash(properties.getCdnUrl());
        if (!cdn.isBlank()) {
            return cdn;
        }
        String endpoint = trimTrailingSlash(properties.getEndpoint());
        if (!endpoint.isBlank()) {
            return endpoint + "/" + properties.getBucket();
        }
        String region = regionName();
        String host = "us-east-1".equals(region)
                ? "s3.amazonaws.com" : "s3." + region + ".amazonaws.com";
        return "https://" + properties.getBucket() + "." + host;
    }

    private String regionName() {
        String region = properties.getRegion();
        return region == null || region.isBlank() ? DEFAULT_REGION : region.trim();
    }

    private String buildKey(String extension) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String prefix = properties.getKeyPrefix();
        String cleanPrefix = prefix == null ? "" : prefix.trim().replaceAll("^/+|/+$", "");
        String id = UUID.randomUUID().toString().replace("-", "");
        return (cleanPrefix.isEmpty() ? "" : cleanPrefix + "/") + today.getYear() + "/"
                + String.format(Locale.ROOT, "%02d", today.getMonthValue()) + "/" + id + extension;
    }

    private static boolean isAbsolute(String value) {
        return value.startsWith("http://") || value.startsWith("https://");
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String stripLeadingSlash(String value) {
        return value.startsWith("/") ? value.substring(1) : value;
    }
}
