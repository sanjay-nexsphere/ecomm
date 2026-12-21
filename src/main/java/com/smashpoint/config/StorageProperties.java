package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

/**
 * Media storage configuration. Providers:
 * <ul>
 *   <li>{@code s3} — AWS S3 or any S3-compatible endpoint (MinIO, Cloudflare R2, etc.)</li>
 *   <li>{@code oracle} — native Oracle Cloud Infrastructure Object Storage via the OCI Java SDK</li>
 * </ul>
 * Only object keys are persisted in the database. {@code cdn-url} is prefixed to keys when
 * responses are rendered, so the storefront always reads media through the CDN.
 */
@Getter
@Setter
public class StorageProperties {
    private String provider = "";
    private String cdnUrl = "";
    private String bucket = "";
    private String region = "";
    private String endpoint = "";
    private String accessKey = "";
    private String secretKey = "";
    private String keyPrefix = "products";
    private boolean pathStyleAccess;

    /** Oracle Object Storage namespace; discovered through the API when blank. */
    private String namespace = "";
    /** Oracle authentication: {@code config_file}, {@code simple} or {@code instance_principals}. */
    private String oracleAuth = "config_file";
    private String oracleConfigFile = "";
    private String oracleProfile = "DEFAULT";
    private String oraclePassphrase = "";
    private String oracleTenancyOcid = "";
    private String oracleUserOcid = "";
    private String oracleFingerprint = "";
    private String oraclePrivateKeyPath = "";
    private String oraclePrivateKey = "";
}
