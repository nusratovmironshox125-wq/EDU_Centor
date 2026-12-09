package uz.educentor.insight.dashboard.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.insight.dashboard.dto.AdminDashboard;
import uz.educentor.insight.dashboard.dto.TeacherDashboard;
import uz.educentor.insight.dashboard.service.DashboardService;
import uz.educentor.insight.stats.dto.StudentStats;

import java.util.UUID;

@Tag(name = "Dashboards")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboards;
    private final ResponseFactory responses;

    @Operation(summary = "Center dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public uz.educentor.common.api.ApiResponse<AdminDashboard> admin() {
        return responses.ok(dashboards.admin());
    }

    @Operation(summary = "Own groups with students, payment badges and risk")
    @PreAuthorize("hasRole('TEACHER')")
    @GetMapping("/teacher")
    public uz.educentor.common.api.ApiResponse<TeacherDashboard> teacher() {
        return responses.ok(dashboards.teacher());
    }

    @Operation(summary = "Own attendance, grades, videos and payments")
    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/student")
    public uz.educentor.common.api.ApiResponse<StudentStats> student() {
        return responses.ok(dashboards.student());
    }

    @Operation(summary = "Dashboard of a linked child, with risk level")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your child")})
    @PreAuthorize("hasRole('PARENT')")
    @GetMapping("/parent/{studentId}")
    public uz.educentor.common.api.ApiResponse<StudentStats> parent(@PathVariable UUID studentId) {
        return responses.ok(dashboards.parent(studentId));
    }
}
