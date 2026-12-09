package uz.educentor.billing.report.controller;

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
import uz.educentor.billing.charge.dto.ChargeResponse;
import uz.educentor.billing.payment.dto.PaymentResponse;
import uz.educentor.billing.report.dto.StudentDebtResponse;
import uz.educentor.billing.report.service.BillingReportService;
import uz.educentor.common.api.ResponseFactory;

import java.util.List;
import java.util.UUID;

@Tag(name = "Student billing")
@RestController
@RequestMapping("/api/v1/students/{studentId}")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'STUDENT', 'PARENT')")
public class StudentBillingController {

    private final BillingReportService reports;
    private final ResponseFactory responses;

    @Operation(summary = "Payments of a student")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @GetMapping("/payments")
    public uz.educentor.common.api.ApiResponse<List<PaymentResponse>> payments(@PathVariable UUID studentId) {
        return responses.ok(reports.studentPayments(studentId));
    }

    @Operation(summary = "Monthly charges of a student with status (payment calendar)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @GetMapping("/payment-calendar")
    public uz.educentor.common.api.ApiResponse<List<ChargeResponse>> calendar(@PathVariable UUID studentId) {
        return responses.ok(reports.paymentCalendar(studentId));
    }

    @Operation(summary = "Total debt, credit and open charges of a student")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your student")})
    @GetMapping("/debt")
    public uz.educentor.common.api.ApiResponse<StudentDebtResponse> debt(@PathVariable UUID studentId) {
        return responses.ok(reports.studentDebt(studentId));
    }
}
