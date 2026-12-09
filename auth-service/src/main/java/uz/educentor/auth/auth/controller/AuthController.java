package uz.educentor.auth.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.auth.auth.dto.LoginRequest;
import uz.educentor.auth.auth.dto.RefreshRequest;
import uz.educentor.auth.auth.dto.TokenResponse;
import uz.educentor.auth.auth.service.AuthService;
import uz.educentor.common.api.ResponseFactory;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ResponseFactory responses;

    @Operation(summary = "Log in with phone or email")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens issued"),
            @ApiResponse(responseCode = "401", description = "Wrong login or password")
    })
    @PostMapping("/login")
    public uz.educentor.common.api.ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return responses.ok(authService.login(request));
    }

    @Operation(summary = "Exchange a refresh token for new tokens (rotation)")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens issued"),
            @ApiResponse(responseCode = "401", description = "Invalid, expired or reused refresh token")
    })
    @PostMapping("/refresh")
    public uz.educentor.common.api.ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return responses.ok(authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "Revoke a refresh token")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logged out"),
            @ApiResponse(responseCode = "401", description = "No access token")
    })
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }
}
