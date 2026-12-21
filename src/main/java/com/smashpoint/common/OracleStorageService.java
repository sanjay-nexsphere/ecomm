package com.smashpoint.common;

import com.oracle.bmc.Region;
import com.oracle.bmc.auth.AbstractAuthenticationDetailsProvider;
import com.oracle.bmc.auth.ConfigFileAuthenticationDetailsProvider;
import com.oracle.bmc.auth.InstancePrincipalsAuthenticationDetailsProvider;
import com.oracle.bmc.auth.RegionProvider;
import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimplePrivateKeySupplier;
import com.oracle.bmc.auth.StringPrivateKeySupplier;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.smashpoint.config.AppProperties;
import com.smashpoint.config.StorageProperties;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

/**
 * Native Oracle Cloud Infrastructure Object Storage backend using the OCI Java SDK.
 * Objects are uploaded to {@code app.storage.bucket} under generated keys; the database
 * stores only those keys and responses resolve them through {@code app.storage.cdn-url}
 * (or the bucket's Object Storage URL when no CDN is configured).
 */
@Slf4j
public class OracleStorageService implements StorageService {

    private static final Pattern OBJECT_PATH = Pattern.compile("^https?://[^/]+/n/[^/]+/b/([^/]+)/o/(.+)$");

    private final StorageProperties properties;
    private final ObjectStorageClient client;
    private final Region region;
    private volatile String discoveredNamespace;

    public OracleStorageService(AppProperties appProperties) {
        this.properties = appProperties.getStorage();
        if (properties.getBucket() == null || properties.getBucket().isBlank()) {
            throw new IllegalStateException("app.storage.bucket must be set when the storage provider is oracle.");
        }
        AbstractAuthenticationDetailsProvider auth = buildAuth(properties);
        this.region = resolveRegion(properties, auth);
        String endpoint = trim(properties.getEndpoint());
        ObjectStorageClient.Builder builder = ObjectStorageClient.builder();
        if (!endpoint.isEmpty()) {
            // The OCI SDK resets a custom endpoint when builder.region(...) is also set, so the
            // signing region has to come from the auth provider in that case.
            if (!(auth instanceof RegionProvider provider) || provider.getRegion() == null) {
                throw new IllegalStateException("A region is required when app.storage.endpoint is set: "
                        + "configure region in the OCI config file (or use simple/instance auth).");
            }
            builder.endpoint(endpoint);
        } else {
            builder.region(region);
        }
        this.client = builder.build(auth);
        log.info("Oracle Cloud Object Storage media provider ready (region={}, bucket={}, endpoint={}, cdn={}).",
                region.getRegionId(), bucketName(), endpoint.isEmpty() ? "default" : endpoint,
                trim(properties.getCdnUrl()).isEmpty() ? "none" : trim(properties.getCdnUrl()));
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
        try (InputStream body = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .namespaceName(namespace())
                    .bucketName(bucketName())
                    .objectName(key)
                    .putObjectBody(body)
                    .contentLength(file.getSize())
                    .contentType(contentType)
                    .cacheControl("public, max-age=31536000, immutable")
                    .build();
            client.putObject(request);
            return key;
        } catch (IOException | RuntimeException ex) {
            log.error("Oracle Object Storage upload failed for {}", key, ex);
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
        String cdn = trimTrailingSlash(properties.getCdnUrl());
        if (!cdn.isBlank()) {
            return cdn + "/" + stripLeadingSlash(value);
        }
        try {
            String base = trimTrailingSlash(properties.getEndpoint());
            if (base.isBlank()) {
                base = "https://objectstorage." + region.getRegionId() + ".oraclecloud.com";
            }
            String key = stripLeadingSlash(value);
            return base + "/n/" + namespace() + "/b/" + bucketName() + "/o/" + encodeObjectName(key);
        } catch (RuntimeException ex) {
            log.error("Could not resolve Oracle Object Storage URL for {}", value, ex);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR",
                    "Media storage is not configured correctly.");
        }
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
        if (isAbsolute(value)) {
            Matcher matcher = OBJECT_PATH.matcher(value);
            if (matcher.matches() && bucketName().equals(matcher.group(1))) {
                return URLDecoder.decode(matcher.group(2).replace("+", "%2B"), StandardCharsets.UTF_8);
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
                    .namespaceName(namespace())
                    .bucketName(bucketName())
                    .objectName(key)
                    .build());
        } catch (RuntimeException ex) {
            log.warn("Could not delete Oracle Object Storage object {}: {}", key, ex.getMessage());
        }
    }

    @PreDestroy
    public void close() {
        client.close();
    }

    private static AbstractAuthenticationDetailsProvider buildAuth(StorageProperties properties) {
        String mode = trim(properties.getOracleAuth()).toLowerCase(Locale.ROOT).replace('-', '_');
        if (mode.isEmpty() || "config_file".equals(mode) || "config".equals(mode)) {
            return configFileAuth(properties);
        }
        if ("simple".equals(mode)) {
            return simpleAuth(properties);
        }
        if ("instance_principals".equals(mode) || "instance".equals(mode)) {
            return InstancePrincipalsAuthenticationDetailsProvider.builder().build();
        }
        throw new IllegalStateException("Unsupported app.storage.oracle-auth '" + properties.getOracleAuth()
                + "'. Use config_file, simple or instance_principals.");
    }

    private static ConfigFileAuthenticationDetailsProvider configFileAuth(StorageProperties properties) {
        String path = trim(properties.getOracleConfigFile());
        if (path.isEmpty()) {
            path = Path.of(System.getProperty("user.home", "."), ".oci", "config").toString();
        } else {
            path = expandHome(path);
        }
        String profile = trim(properties.getOracleProfile());
        if (profile.isEmpty()) {
            profile = "DEFAULT";
        }
        try {
            return new ConfigFileAuthenticationDetailsProvider(path, profile);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the OCI config file '" + path + "' (profile '"
                    + profile + "'). Create an API key configuration or use oracle-auth=simple.", ex);
        }
    }

    private static SimpleAuthenticationDetailsProvider simpleAuth(StorageProperties properties) {
        String tenancy = trim(properties.getOracleTenancyOcid());
        String user = trim(properties.getOracleUserOcid());
        String fingerprint = trim(properties.getOracleFingerprint());
        String pem = trim(properties.getOraclePrivateKey());
        String pemPath = trim(properties.getOraclePrivateKeyPath());
        if (tenancy.isEmpty() || user.isEmpty() || fingerprint.isEmpty()
                || (pem.isEmpty() && pemPath.isEmpty())) {
            throw new IllegalStateException("Oracle simple auth requires app.storage.oracle-tenancy-ocid, "
                    + "oracle-user-ocid, oracle-fingerprint and oracle-private-key-path (or oracle-private-key).");
        }
        Region region = ociRegion(properties.getRegion());
        if (region == null) {
            throw new IllegalStateException("app.storage.region must be an OCI region identifier "
                    + "(for example ap-mumbai-1) when app.storage.oracle-auth=simple.");
        }
        SimpleAuthenticationDetailsProvider.SimpleAuthenticationDetailsProviderBuilder builder =
                SimpleAuthenticationDetailsProvider.builder()
                        .tenantId(tenancy)
                        .userId(user)
                        .fingerprint(fingerprint)
                        .region(region)
                        .privateKeySupplier(pem.isEmpty()
                                ? new SimplePrivateKeySupplier(expandHome(pemPath))
                                : new StringPrivateKeySupplier(pem));
        String passphrase = properties.getOraclePassphrase();
        if (passphrase != null && !passphrase.isEmpty()) {
            builder.passphraseCharacters(passphrase.toCharArray());
        }
        return builder.build();
    }

    private static Region resolveRegion(StorageProperties properties,
                                        AbstractAuthenticationDetailsProvider auth) {
        String configured = trim(properties.getRegion());
        Region region = ociRegion(configured);
        if (region == null && !configured.isEmpty()) {
            log.warn("app.storage.region '{}' is not an OCI region identifier; "
                    + "falling back to the OCI SDK configuration.", configured);
        }
        if (region == null && auth instanceof RegionProvider provider) {
            region = provider.getRegion();
        }
        if (region == null) {
            throw new IllegalStateException("Set app.storage.region to an OCI region identifier "
                    + "such as ap-mumbai-1 (or configure region in the OCI config file).");
        }
        return region;
    }

    private static Region ociRegion(String value) {
        String regionId = trim(value);
        return regionId.isEmpty() ? null : Region.fromRegionCodeOrId(regionId);
    }

    private String namespace() {
        String configured = trim(properties.getNamespace());
        if (!configured.isEmpty()) {
            return configured;
        }
        String cached = discoveredNamespace;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (discoveredNamespace == null) {
                try {
                    String value = client.getNamespace(GetNamespaceRequest.builder().build()).getValue();
                    if (value == null || value.isBlank()) {
                        throw new IllegalStateException("Oracle Object Storage returned an empty namespace.");
                    }
                    discoveredNamespace = value.trim();
                } catch (RuntimeException ex) {
                    throw new IllegalStateException("Could not determine the Oracle Object Storage namespace. "
                            + "Set app.storage.namespace (STORAGE_ORACLE_NAMESPACE).", ex);
                }
            }
            return discoveredNamespace;
        }
    }

    private String bucketName() {
        return properties.getBucket().trim();
    }

    private String buildKey(String extension) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String prefix = properties.getKeyPrefix();
        String cleanPrefix = prefix == null ? "" : prefix.trim().replaceAll("^/+|/+$", "");
        String id = UUID.randomUUID().toString().replace("-", "");
        return (cleanPrefix.isEmpty() ? "" : cleanPrefix + "/") + today.getYear() + "/"
                + String.format(Locale.ROOT, "%02d", today.getMonthValue()) + "/" + id + extension;
    }

    private static String encodeObjectName(String key) {
        String[] segments = key.split("/", -1);
        StringBuilder encoded = new StringBuilder(key.length() + 16);
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                encoded.append('/');
            }
            encoded.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return encoded.toString();
    }

    private static String expandHome(String path) {
        if ("~".equals(path)) {
            return System.getProperty("user.home", "");
        }
        if (path.startsWith("~/") || path.startsWith("~\\")) {
            return Path.of(System.getProperty("user.home", "."), path.substring(2)).toString();
        }
        return path;
    }

    private static boolean isAbsolute(String value) {
        return value.startsWith("http://") || value.startsWith("https://");
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private static String stripLeadingSlash(String value) {
        return value.startsWith("/") ? value.substring(1) : value;
    }
}
