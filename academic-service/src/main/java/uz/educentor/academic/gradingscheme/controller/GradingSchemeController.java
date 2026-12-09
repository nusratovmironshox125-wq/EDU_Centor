package uz.educentor.academic.gradingscheme.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeRequest;
import uz.educentor.academic.gradingscheme.dto.GradingSchemeResponse;
import uz.educentor.academic.gradingscheme.service.GradingSchemeService;
import uz.educentor.common.api.PageResponse;
import uz.educentor.common.api.ResponseFactory;

@Tag(name = "Grading schemes")
@RestController
@RequestMapping("/api/v1/grading-schemes")
@RequiredArgsConstructor
public class GradingSchemeController {

    private final GradingSchemeService schemes;
    private final ResponseFactory responses;

    @Operation(summary = "List grading schemes")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK"))
    @GetMapping
    public uz.educentor.common.api.ApiResponse<PageResponse<GradingSchemeResponse>> list(
            @ParameterObject @PageableDefault(sort = "name") Pageable pageable) {
        return responses.ok(PageResponse.from(schemes.list(pageable)));
    }

    @Operation(summary = "Create a grading scheme (thresholds in config)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "409", description = "Name taken")})
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<GradingSchemeResponse> create(
            @Valid @RequestBody GradingSchemeRequest request) {
        return responses.ok(schemes.create(request));
    }
}
