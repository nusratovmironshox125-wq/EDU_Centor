package uz.educentor.learning.submission.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.learning.submission.dto.GradeSubmissionRequest;
import uz.educentor.learning.submission.dto.StoredFile;
import uz.educentor.learning.submission.dto.SubmissionResponse;
import uz.educentor.learning.submission.service.SubmissionService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Tag(name = "Submissions")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissions;
    private final ResponseFactory responses;

    @Operation(summary = "Submit an answer (multipart: file, text or link). Every submission is a new version")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Wrong content, size or type"),
            @ApiResponse(responseCode = "403", description = "Not a student of the group")})
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping(path = "/assignments/{assignmentId}/submissions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<SubmissionResponse> submit(
            @PathVariable UUID assignmentId,
            @RequestPart(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "text", required = false) String text,
            @RequestParam(name = "link", required = false) String link) {
        return responses.ok(submissions.submit(assignmentId, file, text, link));
    }

    @Operation(summary = "Latest submission of every student (filters: late, graded)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/assignments/{assignmentId}/submissions")
    public uz.educentor.common.api.ApiResponse<List<SubmissionResponse>> list(
            @PathVariable UUID assignmentId, @RequestParam(required = false) Boolean late,
            @RequestParam(required = false) Boolean graded) {
        return responses.ok(submissions.list(assignmentId, late, graded));
    }

    @Operation(summary = "Own submissions of the current student for an assignment (every version, oldest first)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/assignments/{assignmentId}/submissions/mine")
    public uz.educentor.common.api.ApiResponse<List<SubmissionResponse>> mine(@PathVariable UUID assignmentId) {
        return responses.ok(submissions.mine(assignmentId));
    }

    @Operation(summary = "Download the file of a submission")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "File"),
            @ApiResponse(responseCode = "403", description = "Not your submission"),
            @ApiResponse(responseCode = "404", description = "No file")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    @GetMapping("/submissions/{id}/file")
    public ResponseEntity<InputStreamResource> file(@PathVariable UUID id) {
        StoredFile file = submissions.file(id);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString());
        if (file.sizeBytes() != null) {
            response.contentLength(file.sizeBytes());
        }
        return response.body(new InputStreamResource(file.content()));
    }

    @Operation(summary = "Grade the assignment of this student (score from 0 to max score)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Score above max score"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasRole('TEACHER')")
    @PutMapping("/submissions/{id}/grade")
    public uz.educentor.common.api.ApiResponse<SubmissionResponse> grade(
            @PathVariable UUID id, @Valid @RequestBody GradeSubmissionRequest request) {
        return responses.ok(submissions.grade(id, request));
    }
}
