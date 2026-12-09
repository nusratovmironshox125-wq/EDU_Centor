package uz.educentor.learning.grade.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.learning.grade.dto.GradeHistoryResponse;
import uz.educentor.learning.grade.dto.GradeResponse;
import uz.educentor.learning.grade.dto.GradebookResponse;
import uz.educentor.learning.grade.dto.ManualGradeRequest;
import uz.educentor.learning.grade.dto.StudentGradesResponse;
import uz.educentor.learning.grade.service.GradeReportService;
import uz.educentor.learning.grade.service.GradeService;

import java.util.List;
import java.util.UUID;

@Tag(name = "Grades")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class GradeController {

    private final GradeService gradeService;
    private final GradeReportService reports;
    private final ResponseFactory responses;

    @Operation(summary = "Put a grade typed in by the teacher (exam by default)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Student is not in the group"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasRole('TEACHER')")
    @PostMapping("/groups/{groupId}/grades")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<GradeResponse> create(@PathVariable UUID groupId,
                                                                     @Valid @RequestBody ManualGradeRequest request) {
        return responses.ok(gradeService.recordManual(groupId, request));
    }

    @Operation(summary = "Gradebook: every student with component averages and final grade")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/groups/{groupId}/gradebook")
    public uz.educentor.common.api.ApiResponse<GradebookResponse> gradebook(@PathVariable UUID groupId) {
        return responses.ok(reports.gradebook(groupId));
    }

    @Operation(summary = "Grades of a student with final grade per group (filter: groupId)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @GetMapping("/students/{studentId}/grades")
    public uz.educentor.common.api.ApiResponse<StudentGradesResponse> studentGrades(
            @PathVariable UUID studentId, @RequestParam(required = false) UUID groupId) {
        return responses.ok(reports.studentGrades(studentId, groupId));
    }

    @Operation(summary = "Change log of a grade")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/grades/{gradeId}/history")
    public uz.educentor.common.api.ApiResponse<List<GradeHistoryResponse>> history(@PathVariable UUID gradeId) {
        return responses.ok(gradeService.history(gradeId));
    }
}
