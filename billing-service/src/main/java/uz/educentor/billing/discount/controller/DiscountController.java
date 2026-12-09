package uz.educentor.billing.discount.controller;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.billing.discount.dto.DiscountRequest;
import uz.educentor.billing.discount.dto.DiscountResponse;
import uz.educentor.billing.discount.service.DiscountService;
import uz.educentor.common.api.ResponseFactory;

import java.util.List;
import java.util.UUID;

@Tag(name = "Discounts")
@RestController
@RequestMapping("/api/v1/discounts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DiscountController {

    private final DiscountService discounts;
    private final ResponseFactory responses;

    @Operation(summary = "Discounts of a student")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @GetMapping
    public uz.educentor.common.api.ApiResponse<List<DiscountResponse>> list(@RequestParam UUID studentId) {
        return responses.ok(discounts.ofStudent(studentId));
    }

    @Operation(summary = "Give a student a discount in percent for a date range (applies to new charges)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Validation error")})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<DiscountResponse> create(@Valid @RequestBody DiscountRequest request) {
        return responses.ok(discounts.create(request));
    }

    @Operation(summary = "Remove a discount (charges already created keep their amount)")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "404", description = "Not found")})
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        discounts.delete(id);
    }
}
