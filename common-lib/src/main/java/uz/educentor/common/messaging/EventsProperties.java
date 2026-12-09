package uz.educentor.common.messaging;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.Map;

/**
 * Where the receiving services are.
 *
 * @param urlTemplate base URL of a service; {@code {service}} and {@code {port}} are replaced. Locally every
 *                    service runs on localhost; the docker profile uses {@code http://{service}:{port}}.
 * @param services    explicit base URL per service name; wins over the template
 * @param token       shared secret of the internal endpoint; empty means "derive it from the JWT secret"
 */
@Validated
@ConfigurationProperties(prefix = "educentor.events")
public record EventsProperties(
        @DefaultValue("http://localhost:{port}") @NotBlank String urlTemplate,
        @DefaultValue Map<String, URI> services,
        String token
) {

    public URI baseUrl(String service) {
        URI explicit = services.get(service);
        if (explicit != null) {
            return explicit;
        }
        return URI.create(urlTemplate
                .replace("{service}", service)
                .replace("{port}", Integer.toString(EventRoutes.port(service))));
    }
}
