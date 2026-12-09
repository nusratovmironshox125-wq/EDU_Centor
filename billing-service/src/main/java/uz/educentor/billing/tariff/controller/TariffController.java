package uz.educentor.billing.tariff.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.billing.tariff.dto.TariffRequest;
import uz.educentor.billing.tariff.dto.TariffResponse;
import uz.educentor.billing.tariff.service.TariffService;
import uz.educentor.common.api.ResponseFactory;

import java.util.List;

@Tag(name = "Tariffs")
@RestController
@RequestMapping("/api/v1/tariffs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class TariffController {

    private final TariffService tariffs;
    private final ResponseFactory responses;

    @Operation(summary = "Monthly price of every group: course price, current price and overrides")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @GetMapping
    public uz.educentor.common.api.ApiResponse<List<TariffResponse>> list() {
        return responses.ok(tariffs.list());
    }

    @Operation(summary = "Set a group's monthly price from a period (YYYY-MM) on")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "409", description = "Tariff for this period exists")})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<TariffResponse> create(@Valid @RequestBody TariffRequest request) {
        return responses.ok(tariffs.create(request));
    }
}
