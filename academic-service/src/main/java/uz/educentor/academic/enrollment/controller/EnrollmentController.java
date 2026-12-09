package uz.educentor.academic.enrollment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.academic.enrollment.dto.EnrollRequest;
import uz.educentor.academic.enrollment.dto.EnrollmentResponse;
import uz.educentor.academic.enrollment.dto.EnrollmentStatusRequest;
import uz.educentor.academic.enrollment.dto.GroupStudentResponse;
import uz.educentor.academic.enrollment.service.EnrollmentService;
import uz.educentor.common.api.ResponseFactory;

import java.util.List;
import java.util.UUID;

@Tag(name = "Enrollments")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollments;
    private final ResponseFactory responses;

    @Operation(summary = "Enroll a student (atomic seat reservation)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Enrolled"),
            @ApiResponse(responseCode = "409", description = "Group full or already enrolled")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/groups/{groupId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<EnrollmentResponse> enroll(@PathVariable UUID groupId,
                                                                          @Valid @RequestBody EnrollRequest request) {
        return responses.ok(enrollments.enroll(groupId, request));
    }

    @Operation(summary = "Remove a student from a group (status LEFT)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Left"),
            @ApiResponse(responseCode = "404", description = "Not enrolled")})
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/groups/{groupId}/enrollments/{studentId}")
    public uz.educentor.common.api.ApiResponse<EnrollmentResponse> leave(@PathVariable UUID groupId,
                                                                         @PathVariable UUID studentId) {
        return responses.ok(enrollments.leave(groupId, studentId));
    }

    @Operation(summary = "Freeze, reactivate or close an enrollment")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Changed"),
            @ApiResponse(responseCode = "409", description = "No free seat to reactivate")})
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/enrollments/{id}/status")
    public uz.educentor.common.api.ApiResponse<EnrollmentResponse> changeStatus(
            @PathVariable UUID id, @Valid @RequestBody EnrollmentStatusRequest request) {
        return responses.ok(enrollments.changeStatus(id, request.status()));
    }

    @Operation(summary = "Students of a group (with payment badge)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/groups/{groupId}/students")
    public uz.educentor.common.api.ApiResponse<List<GroupStudentResponse>> students(@PathVariable UUID groupId) {
        return responses.ok(enrollments.students(groupId));
    }
}
