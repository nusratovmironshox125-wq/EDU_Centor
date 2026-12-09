package uz.educentor.notification.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.notification.notification.dto.NotificationResponse;
import uz.educentor.notification.notification.service.NotificationService;

import java.util.Map;
import java.util.UUID;

@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationService notifications;
    private final ResponseFactory responses;

    @Operation(summary = "Own in-app notifications, newest first")
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<NotificationResponse>> mine(
            @RequestParam(defaultValue = "false") boolean unread,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return responses.ok(PageResponse.from(notifications.mine(unread,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE)))));
    }

    @Operation(summary = "Number of unread in-app notifications")
    @GetMapping("/unread-count")
    public uz.educentor.common.api.ApiResponse<Map<String, Long>> unreadCount() {
        return responses.ok(Map.of("unread", notifications.unreadCount()));
    }

    @Operation(summary = "Mark an own notification as read")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "No such notification of yours")})
    @PatchMapping("/{id}/read")
    public uz.educentor.common.api.ApiResponse<NotificationResponse> markRead(@PathVariable UUID id) {
        return responses.ok(notifications.markRead(id));
    }
}
