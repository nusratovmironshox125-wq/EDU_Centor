package uz.educentor.academic.attendance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.academic.attendance.dto.AttendanceMarkRequest;
import uz.educentor.academic.attendance.dto.AttendanceResponse;
import uz.educentor.academic.attendance.dto.StudentAttendanceResponse;
import uz.educentor.academic.attendance.service.AttendanceService;
import uz.educentor.common.api.ResponseFactory;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag(name = "Attendance")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendance;
    private final ResponseFactory responses;

    @Operation(summary = "Attendance of a lesson")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/lessons/{lessonId}/attendance")
    public uz.educentor.common.api.ApiResponse<List<AttendanceResponse>> forLesson(@PathVariable UUID lessonId) {
        return responses.ok(attendance.forLesson(lessonId));
    }

    @Operation(summary = "Save attendance of a lesson in bulk (PRESENT, ABSENT, LATE)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Saved"),
            @ApiResponse(responseCode = "400", description = "Student not in group"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PutMapping("/lessons/{lessonId}/attendance")
    public uz.educentor.common.api.ApiResponse<List<AttendanceResponse>> mark(
            @PathVariable UUID lessonId, @Valid @RequestBody AttendanceMarkRequest request) {
        return responses.ok(attendance.mark(lessonId, request));
    }

    @Operation(summary = "Attendance history and rate of a student (filters: groupId, from, to)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @GetMapping("/students/{studentId}/attendance")
    public uz.educentor.common.api.ApiResponse<StudentAttendanceResponse> forStudent(
            @PathVariable UUID studentId,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return responses.ok(attendance.forStudent(studentId, groupId, from, to));
    }
}
