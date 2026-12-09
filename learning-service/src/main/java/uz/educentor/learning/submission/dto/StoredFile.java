package uz.educentor.learning.submission.dto;

import java.io.InputStream;

public record StoredFile(String fileName, String contentType, Long sizeBytes, InputStream content) {
}
