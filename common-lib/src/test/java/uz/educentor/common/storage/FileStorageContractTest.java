package uz.educentor.common.storage;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Shared contract (LSP): every {@link FileStorage} implementation must pass these tests.
 */
public abstract class FileStorageContractTest {

    protected abstract FileStorage storage();

    @Test
    void upload_thenDownload_returnsSameBytes() throws Exception {
        String key = newKey();
        byte[] content = "hello edu-centor".getBytes(StandardCharsets.UTF_8);

        storage().upload(key, new ByteArrayInputStream(content), content.length, "text/plain");

        try (InputStream in = storage().download(key)) {
            assertThat(in.readAllBytes()).isEqualTo(content);
        }
    }

    @Test
    void upload_sameKeyTwice_replacesContent() throws Exception {
        String key = newKey();
        upload(key, "first");
        upload(key, "second");

        try (InputStream in = storage().download(key)) {
            assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("second");
        }
    }

    @Test
    void download_missingKey_throwsFileNotFound() {
        assertThatThrownBy(() -> storage().download(newKey()))
                .isInstanceOf(FileNotFoundInStorageException.class);
    }

    @Test
    void delete_existingKey_removesObject() {
        String key = newKey();
        upload(key, "temp");

        storage().delete(key);

        assertThatThrownBy(() -> storage().download(key)).isInstanceOf(FileNotFoundInStorageException.class);
    }

    @Test
    void delete_missingKey_doesNotThrow() {
        assertThatCode(() -> storage().delete(newKey())).doesNotThrowAnyException();
    }

    private void upload(String key, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        storage().upload(key, new ByteArrayInputStream(bytes), bytes.length, "text/plain");
    }

    private static String newKey() {
        return "contract/" + UUID.randomUUID();
    }
}
