package uz.educentor.billing.payment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.billing.payment.dto.PaymentRequest;
import uz.educentor.billing.payment.dto.PaymentResponse;
import uz.educentor.billing.payment.dto.PaymentResult;
import uz.educentor.billing.payment.entity.PaymentMethod;
import uz.educentor.billing.payment.service.PaymentService;
import uz.educentor.billing.report.controller.FileResponses;
import uz.educentor.billing.report.dto.DebtorRow;
import uz.educentor.billing.report.dto.StatusRow;
import uz.educentor.billing.report.service.BillingReportService;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Tag(name = "Payments")
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String REPLAYED = "Idempotent-Replayed";

    private final PaymentService payments;
    private final BillingReportService reports;
    private final ResponseFactory responses;

    @Operation(summary = "Record a payment; it closes the oldest charges first (FIFO). "
            + "A repeated Idempotency-Key returns the first payment")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Recorded"),
            @ApiResponse(responseCode = "200", description = "Same key seen before; stored payment returned"),
            @ApiResponse(responseCode = "400", description = "Missing Idempotency-Key or validation error"),
            @ApiResponse(responseCode = "409", description = "Key reused for a different payment")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<uz.educentor.common.api.ApiResponse<PaymentResponse>> create(
            @Parameter(required = true) @RequestHeader(name = IDEMPOTENCY_KEY, required = false) String key,
            @Valid @RequestBody PaymentRequest request) {
        PaymentResult result = payments.record(key, request);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .header(REPLAYED, String.valueOf(result.replayed()))
                .body(responses.ok(result.payment()));
    }

    @Operation(summary = "Search payments (filters: studentId, from, to, method)")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<PaymentResponse>> search(
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) PaymentMethod method,
            @ParameterObject @PageableDefault(sort = "paidAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return responses.ok(PageResponse.from(payments.search(studentId, from, to, method, pageable)));
    }

    @Operation(summary = "Receipt of a payment as PDF")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "PDF"),
            @ApiResponse(responseCode = "403", description = "Not your payment")})
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT', 'PARENT')")
    @GetMapping("/{id}/receipt")
    public ResponseEntity<byte[]> receipt(@PathVariable UUID id) {
        return FileResponses.attachment(reports.receipt(id));
    }

    @Operation(summary = "Payment badges of a group for a period. Teachers get no amounts")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @GetMapping("/status")
    public uz.educentor.common.api.ApiResponse<List<StatusRow>> status(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth period) {
        return responses.ok(reports.statuses(groupId, period));
    }

    @Operation(summary = "Debtors: overdue charges (filters: groupId, period, minDays)")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/debtors")
    public uz.educentor.common.api.ApiResponse<PageResponse<DebtorRow>> debtors(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth period,
            @RequestParam(defaultValue = "0") int minDays,
            @ParameterObject @PageableDefault(sort = {"period", "dueDate"}) Pageable pageable) {
        return responses.ok(PageResponse.from(reports.debtors(groupId, period, minDays, pageable)));
    }

    @Operation(summary = "Debtors as an Excel file")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "XLSX"))
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/debtors/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth period,
            @RequestParam(defaultValue = "0") int minDays) {
        return FileResponses.attachment(reports.debtorsExcel(groupId, period, minDays));
    }
}
