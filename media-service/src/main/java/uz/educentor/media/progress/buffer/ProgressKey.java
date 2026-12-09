package uz.educentor.media.progress.buffer;

import java.util.UUID;

public record ProgressKey(UUID videoId, UUID studentId) {

    private static final String SEPARATOR = ":";

    public String encode() {
        return videoId + SEPARATOR + studentId;
    }

    public static ProgressKey decode(String value) {
        int split = value.indexOf(SEPARATOR);
        return new ProgressKey(UUID.fromString(value.substring(0, split)), UUID.fromString(value.substring(split + 1)));
    }
}
