package uz.educentor.common.storage;

/**
 * The storage backend failed.
 */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
