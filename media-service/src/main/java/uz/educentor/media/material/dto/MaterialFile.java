package uz.educentor.media.material.dto;

import java.io.InputStream;

/**
 * A material file ready to stream to the client.
 */
public record MaterialFile(String fileName, String contentType, long sizeBytes, InputStream content) {
}
