package uz.educentor.common.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test double for {@link FileStorage}: keeps objects in memory. Passes the same contract test as MinIO.
 */
public class InMemoryFileStorage implements FileStorage, PresignedUrlProvider {

    private final Map<String, StoredObject> objects = new ConcurrentHashMap<>();

    @Override
    public void upload(String key, InputStream content, long size, String contentType) {
        try {
            objects.put(key, new StoredObject(content.readAllBytes(), contentType));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public InputStream download(String key) {
        StoredObject object = objects.get(key);
        if (object == null) {
            throw new FileNotFoundInStorageException(key);
        }
        return new ByteArrayInputStream(object.bytes());
    }

    @Override
    public void delete(String key) {
        objects.remove(key);
    }

    @Override
    public String presignedGetUrl(String key, Duration expiry) {
        return "http://storage.test/" + key + "?expires=" + expiry.toSeconds();
    }

    public boolean contains(String key) {
        return objects.containsKey(key);
    }

    private record StoredObject(byte[] bytes, String contentType) {
    }
}
