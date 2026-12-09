package uz.educentor.media.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalVideoLinkTest {

    private final ExternalVideoLink links = new ExternalVideoLink(Set.of("www.youtube.com", "youtu.be", "vimeo.com"));

    @ParameterizedTest
    @ValueSource(strings = {"https://www.youtube.com/watch?v=abc", "https://youtu.be/abc", "https://vimeo.com/12345",
            "https://WWW.YOUTUBE.COM/watch?v=abc"})
    void normalize_allowedHttpsLink_isAccepted(String link) {
        assertThat(links.normalize(link)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://www.youtube.com/watch?v=abc", "https://evil.example/watch", "javascript:alert(1)",
            "https://user@youtu.be/abc", "not a url", " "})
    void normalize_otherLinks_areRefused(String link) {
        assertThat(links.normalize(link)).isEmpty();
    }
}
