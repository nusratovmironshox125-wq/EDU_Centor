package uz.educentor.common.storage;

import java.io.InputStream;

/**
 * Object storage for uploaded files. Implementations must behave the same way (see the contract test).
 */
public interface FileStorage {

    /**
     * Stores the content under {@code key}, replacing any existing object.
     */
    void upload(String key, InputStream content, long size, String contentType);

    /**
     * @throws FileNotFoundInStorageException if no object exists under {@code key}
     */
    InputStream download(String key);

    /**
     * Deletes the object. Deleting a missing key is not an error.
     */
    void delete(String key);
}
