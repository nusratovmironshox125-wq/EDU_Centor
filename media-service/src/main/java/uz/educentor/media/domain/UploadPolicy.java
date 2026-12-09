package uz.educentor.media.domain;

import java.util.Optional;
import java.util.Set;

/**
 * Size and MIME rules for one kind of upload (NFR-09). Returns the reason a file is refused, if any.
 */
public final class UploadPolicy {

    private static final long BYTES_IN_MB = 1024L * 1024L;

    private final String kind;
    private final long maxBytes;
    private final Set<String> allowedContentTypes;

    public UploadPolicy(String kind, long maxBytes, Set<String> allowedContentTypes) {
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be positive");
        }
        this.kind = kind;
        this.maxBytes = maxBytes;
        this.allowedContentTypes = Set.copyOf(allowedContentTypes);
    }

    public Optional<String> violation(long sizeBytes, String contentType) {
        if (sizeBytes <= 0) {
            return Optional.of(kind + " file is required");
        }
        if (sizeBytes > maxBytes) {
            return Optional.of(kind + " file is larger than " + maxBytes / BYTES_IN_MB + " MB");
        }
        if (contentType == null || !allowedContentTypes.contains(normalize(contentType))) {
            return Optional.of(kind + " file type " + contentType + " is not allowed");
        }
        return Optional.empty();
    }

    public long maxBytes() {
        return maxBytes;
    }

    /** "video/mp4; codecs=avc1" and "VIDEO/MP4" are both "video/mp4". */
    public static String normalize(String contentType) {
        int parameters = contentType.indexOf(';');
        String type = parameters < 0 ? contentType : contentType.substring(0, parameters);
        return type.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
