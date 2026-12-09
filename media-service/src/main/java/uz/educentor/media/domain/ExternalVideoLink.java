package uz.educentor.media.domain;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Accepts only https links to the configured video hosts (YouTube, Vimeo).
 */
public final class ExternalVideoLink {

    private final Set<String> allowedHosts;

    public ExternalVideoLink(Set<String> allowedHosts) {
        this.allowedHosts = Set.copyOf(allowedHosts.stream().map(h -> h.toLowerCase(Locale.ROOT)).toList());
    }

    /** The normalized link, or empty if it is not an https link to an allowed host. */
    public Optional<String> normalize(String link) {
        if (link == null || link.isBlank()) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(link.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || !allowedHosts.contains(uri.getHost().toLowerCase(Locale.ROOT)) || uri.getUserInfo() != null) {
                return Optional.empty();
            }
            return Optional.of(uri.toString());
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
