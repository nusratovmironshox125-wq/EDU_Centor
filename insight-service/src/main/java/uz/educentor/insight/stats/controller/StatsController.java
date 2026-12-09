package uz.educentor.insight.stats.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.insight.stats.dto.AttendanceReport;
import uz.educentor.insight.stats.dto.GroupStats;
import uz.educentor.insight.stats.dto.StudentStats;
import uz.educentor.insight.stats.service.StatsService;

import java.time.LocalDate;
import java.util.UUID;

@Tag(name = "Statistics and reports")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService stats;
    private final ResponseFactory responses;

    @Operation(summary = "Group statistics: attendance, grades, payment badges, risk per student")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/groups/{id}/stats")
    public uz.educentor.common.api.ApiResponse<GroupStats> group(@PathVariable UUID id) {
        return responses.ok(stats.groupStats(id));
    }

    @Operation(summary = "Student statistics in every group (teachers: own groups, no amounts)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student or child")})
    @GetMapping("/students/{id}/stats")
    public uz.educentor.common.api.ApiResponse<StudentStats> student(@PathVariable UUID id) {
        return responses.ok(stats.studentStats(id));
    }

    @Operation(summary = "Attendance report (BR-07) for a period; teachers must pass one of their groups")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/reports/attendance")
    public uz.educentor.common.api.ApiResponse<AttendanceReport> attendance(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return responses.ok(stats.attendanceReport(groupId, from, to));
    }
}
