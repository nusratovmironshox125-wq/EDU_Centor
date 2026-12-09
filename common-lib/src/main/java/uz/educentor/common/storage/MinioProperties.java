package uz.educentor.common.storage;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * MinIO connection settings. Credentials come from the environment ({@code .env}).
 *
 * @param publicEndpoint optional address used in signed download links, for when services reach MinIO through
 *                       a host name the browser can not resolve (for example {@code http://minio:9000} in Docker)
 * @param region         region written into signed links; set so that signing needs no call to MinIO
 */
@Validated
@ConfigurationProperties(prefix = "educentor.storage.minio")
public record MinioProperties(
        @NotBlank String endpoint,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotBlank String bucket,
        String publicEndpoint,
        String region
) {

    public static final String DEFAULT_REGION = "us-east-1";

    public String regionOrDefault() {
        return region == null || region.isBlank() ? DEFAULT_REGION : region;
    }

    public boolean hasPublicEndpoint() {
        return publicEndpoint != null && !publicEndpoint.isBlank();
    }
}
