package uz.educentor.academic.course.controller;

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
import uz.educentor.academic.course.dto.CourseRequest;
import uz.educentor.academic.course.dto.CourseResponse;
import uz.educentor.academic.course.service.CourseService;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;

import java.util.UUID;

@Tag(name = "Courses")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courses;
    private final ResponseFactory responses;

    @Operation(summary = "List courses (filters: subjectId, q)")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<CourseResponse>> list(
            @RequestParam(required = false) UUID subjectId, @RequestParam(required = false) String q,
            @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return responses.ok(PageResponse.from(courses.search(subjectId, q, pageable)));
    }

    @Operation(summary = "Get a course")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @GetMapping("/{id}")
    public uz.educentor.common.api.ApiResponse<CourseResponse> get(@PathVariable UUID id) {
        return responses.ok(courses.get(id));
    }

    @Operation(summary = "Create a course with grading scheme, weights and monthly price")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Weights do not add up to 100")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        return responses.ok(courses.create(request));
    }

    @Operation(summary = "Update a course")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public uz.educentor.common.api.ApiResponse<CourseResponse> update(@PathVariable UUID id,
                                                                      @Valid @RequestBody CourseRequest request) {
        return responses.ok(courses.update(id, request));
    }

    @Operation(summary = "Delete a course without groups")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "409", description = "Has groups")})
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        courses.delete(id);
    }
}
