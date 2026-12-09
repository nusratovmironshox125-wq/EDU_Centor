package uz.educentor.academic.group.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.academic.group.dto.GroupRequest;
import uz.educentor.academic.group.dto.GroupResponse;
import uz.educentor.academic.group.dto.ScheduleRequest;
import uz.educentor.academic.group.entity.GroupStatus;
import uz.educentor.academic.group.service.GroupService;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;

import java.util.UUID;

@Tag(name = "Groups")
@RestController
@RequestMapping("/api/v1/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groups;
    private final ResponseFactory responses;

    @Operation(summary = "List groups (filters: courseId, teacherId, status, q). Teachers see only their own groups")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<GroupResponse>> list(
            @RequestParam(required = false) UUID courseId, @RequestParam(required = false) UUID teacherId,
            @RequestParam(required = false) GroupStatus status, @RequestParam(required = false) String q,
            @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return responses.ok(PageResponse.from(groups.search(courseId, teacherId, status, q, pageable)));
    }

    @Operation(summary = "Get a group with its schedule")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping("/{id}")
    public uz.educentor.common.api.ApiResponse<GroupResponse> get(@PathVariable UUID id) {
        return responses.ok(groups.get(id));
    }

    @Operation(summary = "Create a group")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Validation error or teacher is not active")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<GroupResponse> create(@Valid @RequestBody GroupRequest request) {
        return responses.ok(groups.create(request));
    }

    @Operation(summary = "Update a group (capacity can not drop below enrolled students)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public uz.educentor.common.api.ApiResponse<GroupResponse> update(@PathVariable UUID id,
                                                                     @Valid @RequestBody GroupRequest request) {
        return responses.ok(groups.update(id, request));
    }

    @Operation(summary = "Replace the weekly schedule of a group")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "End time before start time"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/schedule")
    public uz.educentor.common.api.ApiResponse<GroupResponse> replaceSchedule(
            @PathVariable UUID id, @Valid @RequestBody ScheduleRequest request) {
        return responses.ok(groups.replaceSchedule(id, request));
    }
}
