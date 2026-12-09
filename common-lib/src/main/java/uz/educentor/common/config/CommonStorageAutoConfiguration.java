package uz.educentor.common.config;

import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import uz.educentor.common.storage.MinioFileStorage;
import uz.educentor.common.storage.MinioProperties;

/**
 * MinIO storage, active only in services that add the MinIO client and set {@code educentor.storage.minio.*}.
 */
@AutoConfiguration
@ConditionalOnClass(MinioClient.class)
@ConditionalOnProperty(prefix = "educentor.storage.minio", name = "endpoint")
@EnableConfigurationProperties(MinioProperties.class)
public class CommonStorageAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MinioClient minioClient(MinioProperties properties) {
        return MinioClient.builder()
                .endpoint(properties.endpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .region(properties.regionOrDefault())
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public MinioFileStorage minioFileStorage(MinioClient client, MinioProperties properties) {
        if (!properties.hasPublicEndpoint()) {
            return new MinioFileStorage(client, properties.bucket());
        }
        // Signing is offline (the region is fixed), so this client never has to reach the public address.
        MinioClient signer = MinioClient.builder()
                .endpoint(properties.publicEndpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .region(properties.regionOrDefault())
                .build();
        return new MinioFileStorage(client, signer, properties.bucket());
    }
}
