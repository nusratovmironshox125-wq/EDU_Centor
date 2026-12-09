package uz.educentor.learning.assignment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.learning.assignment.dto.AssignmentRequest;
import uz.educentor.learning.assignment.dto.AssignmentResponse;
import uz.educentor.learning.assignment.service.AssignmentService;

import java.util.UUID;

@Tag(name = "Assignments")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignments;
    private final ResponseFactory responses;

    @Operation(summary = "List assignments of a group (group members)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @GetMapping("/groups/{groupId}/assignments")
    public uz.educentor.common.api.ApiResponse<PageResponse<AssignmentResponse>> list(
            @PathVariable UUID groupId,
            @ParameterObject @PageableDefault(sort = "deadline", direction = Sort.Direction.DESC) Pageable pageable) {
        return responses.ok(PageResponse.from(assignments.list(groupId, pageable)));
    }

    @Operation(summary = "Create an assignment (FILE, TEXT, LINK or QUIZ) in own group")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasRole('TEACHER')")
    @PostMapping("/groups/{groupId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<AssignmentResponse> create(
            @PathVariable UUID groupId, @Valid @RequestBody AssignmentRequest request) {
        return responses.ok(assignments.create(groupId, request));
    }

    @Operation(summary = "Get an assignment (group members)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @GetMapping("/assignments/{id}")
    public uz.educentor.common.api.ApiResponse<AssignmentResponse> get(@PathVariable UUID id) {
        return responses.ok(assignments.get(id));
    }

    @Operation(summary = "Update an assignment")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasRole('TEACHER')")
    @PutMapping("/assignments/{id}")
    public uz.educentor.common.api.ApiResponse<AssignmentResponse> update(
            @PathVariable UUID id, @Valid @RequestBody AssignmentRequest request) {
        return responses.ok(assignments.update(id, request));
    }

    @Operation(summary = "Delete an assignment that has no submissions or attempts")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "409", description = "Already in use")})
    @PreAuthorize("hasRole('TEACHER')")
    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        assignments.delete(id);
    }
}
