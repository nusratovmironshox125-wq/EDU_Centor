package uz.educentor.media.domain;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UploadPolicyTest {

    private static final long MB = 1024L * 1024L;
    private final UploadPolicy material = new UploadPolicy("Material", 50 * MB, Set.of("application/pdf"));
    private final UploadPolicy video = new UploadPolicy("Video", 500 * MB, Set.of("video/mp4"));

    @Test
    void violation_exactlyAtLimit_isAccepted() {
        assertThat(material.violation(50 * MB, "application/pdf")).isEmpty();
        assertThat(video.violation(500 * MB, "video/mp4")).isEmpty();
    }

    @Test
    void violation_oneByteOverLimit_isRefused() {
        assertThat(material.violation(50 * MB + 1, "application/pdf")).hasValue("Material file is larger than 50 MB");
        assertThat(video.violation(500 * MB + 1, "video/mp4")).hasValue("Video file is larger than 500 MB");
    }

    @Test
    void violation_wrongOrMissingType_isRefused() {
        assertThat(material.violation(10, "application/x-msdownload")).isPresent();
        assertThat(video.violation(10, "application/pdf")).isPresent();
        assertThat(video.violation(10, null)).isPresent();
    }

    @Test
    void violation_typeWithParametersOrUpperCase_isAccepted() {
        assertThat(video.violation(10, "VIDEO/MP4; codecs=avc1")).isEmpty();
    }

    @Test
    void violation_emptyFile_isRefused() {
        assertThat(material.violation(0, "application/pdf")).hasValue("Material file is required");
    }
}
