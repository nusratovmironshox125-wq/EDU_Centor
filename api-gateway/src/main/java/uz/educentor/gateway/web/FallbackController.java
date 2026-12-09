package uz.educentor.gateway.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Where the circuit breaker sends a request when the service is down, too slow or its circuit is open.
 */
@RestController
@RequiredArgsConstructor
public class FallbackController {

    private final JsonErrorWriter errors;

    @RequestMapping("/fallback/{service}")
    public Mono<Void> fallback(@PathVariable String service, ServerWebExchange exchange) {
        return errors.write(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                service + " service is temporarily unavailable, please try again later");
    }
}
