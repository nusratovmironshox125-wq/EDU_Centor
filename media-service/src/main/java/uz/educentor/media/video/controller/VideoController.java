package uz.educentor.media.video.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.media.video.dto.ExternalVideoRequest;
import uz.educentor.media.video.dto.VideoResponse;
import uz.educentor.media.video.service.VideoService;

import java.util.List;
import java.util.UUID;

@Tag(name = "Videos")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videos;
    private final ResponseFactory responses;

    @Operation(summary = "Upload a video file (multipart: file, title, lessonId, durationSec). Up to 500 MB")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Too large or file type not allowed"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PostMapping(path = "/groups/{groupId}/videos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<VideoResponse> upload(
            @PathVariable UUID groupId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "lessonId", required = false) UUID lessonId,
            @RequestParam(name = "durationSec", required = false) Integer durationSec) {
        return responses.ok(videos.upload(groupId, title, lessonId, durationSec, file));
    }

    @Operation(summary = "Add a YouTube or Vimeo video by link (JSON)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Not an https YouTube/Vimeo link"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PostMapping(path = "/groups/{groupId}/videos", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<VideoResponse> addExternal(
            @PathVariable UUID groupId, @Valid @RequestBody ExternalVideoRequest request) {
        return responses.ok(videos.addExternal(groupId, request));
    }

    @Operation(summary = "Videos of a group, newest first")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @GetMapping("/groups/{groupId}/videos")
    public uz.educentor.common.api.ApiResponse<List<VideoResponse>> list(@PathVariable UUID groupId) {
        return responses.ok(videos.list(groupId));
    }

    @Operation(summary = "Delete a video with its file, progress and statistics")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @DeleteMapping("/videos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        videos.delete(id);
    }
}
