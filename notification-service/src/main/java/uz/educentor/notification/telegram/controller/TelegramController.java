package uz.educentor.notification.telegram.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.notification.config.NotificationProperties;
import uz.educentor.notification.telegram.dto.LinkCodeResponse;
import uz.educentor.notification.telegram.dto.TelegramUpdate;
import uz.educentor.notification.telegram.service.TelegramLinkService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Tag(name = "Telegram")
@RestController
@RequestMapping("/api/v1/telegram")
@RequiredArgsConstructor
public class TelegramController {

    static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final TelegramLinkService links;
    private final NotificationProperties properties;
    private final ResponseFactory responses;

    @Operation(summary = "One-time code (15 minutes) to send to the bot as /start <code>")
    @PreAuthorize("hasRole('PARENT')")
    @PostMapping("/link-code")
    public uz.educentor.common.api.ApiResponse<LinkCodeResponse> linkCode() {
        return responses.ok(links.newCode());
    }

    @Operation(summary = "Telegram webhook; needs the secret token header set with setWebhook")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Handled"),
            @ApiResponse(responseCode = "403", description = "Wrong or missing secret, or webhook disabled")})
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestHeader(name = SECRET_HEADER, required = false) String secret,
                                        @RequestBody(required = false) TelegramUpdate update) {
        NotificationProperties.Telegram telegram = properties.telegram();
        if (!telegram.webhookEnabled() || secret == null || !MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8), telegram.webhookSecret().getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        links.handleUpdate(update);
        return ResponseEntity.ok().build();
    }
}
