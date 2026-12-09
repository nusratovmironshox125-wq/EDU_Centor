package uz.educentor.common.storage;

import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.ByteArrayInputStream;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the {@link FileStorageContractTest} against a real MinIO server (Testcontainers).
 */
@Testcontainers
class MinioFileStorageContractTest extends FileStorageContractTest {

    /** Community build of MinIO; the official image is no longer published (see docs/adr/0003). */
    static final DockerImageName MINIO_IMAGE = DockerImageName.parse("pgsty/minio:RELEASE.2026-08-04T00-00-00Z")
            .asCompatibleSubstituteFor("minio/minio");

    @Container
    static final MinIOContainer MINIO = new MinIOContainer(MINIO_IMAGE);

    private static MinioFileStorage storage;

    @BeforeAll
    static void createStorage() {
        MinioClient client = MinioClient.builder()
                .endpoint(MINIO.getS3URL())
                .credentials(MINIO.getUserName(), MINIO.getPassword())
                .build();
        storage = new MinioFileStorage(client, "contract-test");
    }

    @Override
    protected FileStorage storage() {
        return storage;
    }

    @Test
    void presignedGetUrl_existingKey_returnsSignedUrl() {
        byte[] bytes = {1, 2, 3};
        storage.upload("video/1.mp4", new ByteArrayInputStream(bytes), bytes.length, "video/mp4");

        String url = storage.presignedGetUrl("video/1.mp4", Duration.ofMinutes(10));

        assertThat(url).contains("video/1.mp4").contains("X-Amz-Signature");
    }

    @Test
    void presignedGetUrl_withPublicSigner_usesPublicHostAndStillDownloads() throws Exception {
        byte[] bytes = {4, 5, 6};
        storage.upload("video/2.mp4", new ByteArrayInputStream(bytes), bytes.length, "video/mp4");
        MinioClient internal = MinioClient.builder()
                .endpoint(MINIO.getS3URL())
                .credentials(MINIO.getUserName(), MINIO.getPassword())
                .region("us-east-1")
                .build();
        // The same server under another name: signing must not need a call to this address.
        String publicUrl = MINIO.getS3URL().replace("localhost", "127.0.0.1");
        MinioClient signer = MinioClient.builder()
                .endpoint(publicUrl)
                .credentials(MINIO.getUserName(), MINIO.getPassword())
                .region("us-east-1")
                .build();

        String url = new MinioFileStorage(internal, signer, "contract-test")
                .presignedGetUrl("video/2.mp4", Duration.ofMinutes(10));

        assertThat(url).startsWith(publicUrl);
        try (var in = java.net.URI.create(url).toURL().openStream()) {
            assertThat(in.readAllBytes()).containsExactly(bytes);
        }
    }
}
