package uz.educentor.insight.risk.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.risk.dto.RiskRunResult;
import uz.educentor.insight.risk.service.RiskService;

import java.util.List;
import java.util.UUID;

@Tag(name = "Risk radar")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RiskController {

    private final RiskService risk;
    private final ResponseFactory responses;

    @Operation(summary = "Students by latest weekly risk, highest score first (filters: level, groupId)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/risk/students")
    public uz.educentor.common.api.ApiResponse<List<RiskRow>> students(
            @RequestParam(required = false) RiskLevel level, @RequestParam(required = false) UUID groupId) {
        return responses.ok(risk.students(level, groupId));
    }

    @Operation(summary = "Weekly risk history of a student with reasons")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/students/{id}/risk")
    public uz.educentor.common.api.ApiResponse<List<RiskRow>> history(@PathVariable UUID id) {
        return responses.ok(risk.history(id));
    }

    @Operation(summary = "Recalculate the current week now (the scheduled run is Monday 06:00)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/risk/recalculate")
    public uz.educentor.common.api.ApiResponse<RiskRunResult> recalculate() {
        return responses.ok(risk.calculate(false));
    }
}
