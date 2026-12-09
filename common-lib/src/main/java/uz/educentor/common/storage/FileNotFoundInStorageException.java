package uz.educentor.common.storage;

import uz.educentor.common.exception.ResourceNotFoundException;

/**
 * No object exists under the requested key.
 */
public class FileNotFoundInStorageException extends ResourceNotFoundException {

    public FileNotFoundInStorageException(String key) {
        super("File", key);
    }
}
