package uz.educentor.media.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.storage.FileStorage;
import uz.educentor.common.storage.PresignedUrlProvider;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;

/**
 * Upload, download, signed links and deletion of files, shared by the material and video features.
 * A file is removed from storage only after the database row is gone for good (after commit).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoredObjects {

    private final FileStorage storage;
    private final PresignedUrlProvider links;

    public void store(String key, MultipartFile file, String contentType) {
        try (InputStream in = file.getInputStream()) {
            storage.upload(key, in, file.getSize(), contentType);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        // If the row is not saved after all, the uploaded file must not stay behind.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        removeQuietly(key);
                    }
                }
            });
        }
    }

    public InputStream open(String key) {
        return storage.download(key);
    }

    public String signedLink(String key, Duration ttl) {
        return links.presignedGetUrl(key, ttl);
    }

    public void removeAfterCommit(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            removeQuietly(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                removeQuietly(key);
            }
        });
    }

    private void removeQuietly(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Could not delete stored file {}", key, ex);
        }
    }
}
