package uz.educentor.common.storage;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.http.Method;

import java.io.InputStream;
import java.time.Duration;
import java.util.Set;

/**
 * {@link FileStorage} and {@link PresignedUrlProvider} backed by MinIO (S3 compatible).
 */
public class MinioFileStorage implements FileStorage, PresignedUrlProvider {

    private static final Set<String> MISSING_OBJECT_CODES = Set.of("NoSuchKey", "NoSuchObject");
    /** Let MinIO choose the multipart size. */
    private static final long AUTO_PART_SIZE = -1;

    private final MinioClient client;
    /** Signs download links; may point to a host the browser can reach (see {@link MinioProperties}). */
    private final MinioClient signer;
    private final String bucket;

    public MinioFileStorage(MinioClient client, String bucket) {
        this(client, client, bucket);
    }

    public MinioFileStorage(MinioClient client, MinioClient signer, String bucket) {
        this.client = client;
        this.signer = signer;
        this.bucket = bucket;
    }

    @Override
    public void upload(String key, InputStream content, long size, String contentType) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(content, size, AUTO_PART_SIZE)
                    .contentType(contentType)
                    .build());
        } catch (Exception ex) {
            throw new FileStorageException("Upload failed for " + key, ex);
        }
    }

    @Override
    public InputStream download(String key) {
        try {
            return client.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (ErrorResponseException ex) {
            if (MISSING_OBJECT_CODES.contains(ex.errorResponse().code())) {
                throw new FileNotFoundInStorageException(key);
            }
            throw new FileStorageException("Download failed for " + key, ex);
        } catch (Exception ex) {
            throw new FileStorageException("Download failed for " + key, ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception ex) {
            throw new FileStorageException("Delete failed for " + key, ex);
        }
    }

    @Override
    public String presignedGetUrl(String key, Duration expiry) {
        try {
            return signer.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(key)
                    .expiry(Math.toIntExact(expiry.toSeconds()))
                    .build());
        } catch (Exception ex) {
            throw new FileStorageException("Cannot sign URL for " + key, ex);
        }
    }

    private void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }
}
