package uz.educentor.media.progress.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.media.progress.dto.ProgressRequest;
import uz.educentor.media.progress.dto.ProgressResponse;
import uz.educentor.media.progress.dto.StreamUrlResponse;
import uz.educentor.media.progress.dto.VideoAnalyticsResponse;
import uz.educentor.media.progress.service.ProgressService;

import java.util.UUID;

@Tag(name = "Video playback")
@RestController
@RequestMapping("/api/v1/videos/{id}")
@RequiredArgsConstructor
public class PlaybackController {

    private final ProgressService progress;
    private final ResponseFactory responses;

    @Operation(summary = "Signed link (10 minutes) or YouTube/Vimeo link, plus the position to resume from")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @GetMapping("/stream-url")
    public uz.educentor.common.api.ApiResponse<StreamUrlResponse> streamUrl(@PathVariable UUID id) {
        return responses.ok(progress.streamUrl(id));
    }

    @Operation(summary = "Player report, every 10 seconds. Saved to the database within a minute")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not an active student of the group")})
    @PreAuthorize("hasRole('STUDENT')")
    @PutMapping("/progress")
    public uz.educentor.common.api.ApiResponse<ProgressResponse> record(
            @PathVariable UUID id, @Valid @RequestBody ProgressRequest request) {
        return responses.ok(progress.record(id, request));
    }

    @Operation(summary = "Viewers, completions, drop-off by minute and progress of every student")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/analytics")
    public uz.educentor.common.api.ApiResponse<VideoAnalyticsResponse> analytics(@PathVariable UUID id) {
        return responses.ok(progress.analytics(id));
    }
}
