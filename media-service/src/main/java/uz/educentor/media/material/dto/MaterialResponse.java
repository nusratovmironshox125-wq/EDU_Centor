package uz.educentor.media.material.dto;

import java.time.Instant;
import java.util.UUID;

public record MaterialResponse(UUID id, UUID groupId, UUID lessonId, String title, String fileName,
                               String contentType, long sizeBytes, UUID uploadedBy, Instant createdAt) {
}
