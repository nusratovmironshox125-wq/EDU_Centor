package uz.educentor.academic.subject.controller;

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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.academic.subject.dto.SubjectRequest;
import uz.educentor.academic.subject.dto.SubjectResponse;
import uz.educentor.academic.subject.service.SubjectService;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;

import java.util.UUID;

@Tag(name = "Subjects")
@RestController
@RequestMapping("/api/v1/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjects;
    private final ResponseFactory responses;

    @Operation(summary = "List subjects (filter: q)")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<SubjectResponse>> list(
            @RequestParam(required = false) String q, @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return responses.ok(PageResponse.from(subjects.search(q, pageable)));
    }

    @Operation(summary = "Create a subject")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "409", description = "Name taken")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<SubjectResponse> create(@Valid @RequestBody SubjectRequest request) {
        return responses.ok(subjects.create(request));
    }

    @Operation(summary = "Update a subject")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public uz.educentor.common.api.ApiResponse<SubjectResponse> update(@PathVariable UUID id,
                                                                       @Valid @RequestBody SubjectRequest request) {
        return responses.ok(subjects.update(id, request));
    }

    @Operation(summary = "Delete a subject without courses")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "409", description = "Has courses")})
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        subjects.delete(id);
    }
}
