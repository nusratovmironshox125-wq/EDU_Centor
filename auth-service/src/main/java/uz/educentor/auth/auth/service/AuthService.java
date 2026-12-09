package uz.educentor.auth.auth.service;

import uz.educentor.auth.auth.dto.LoginRequest;
import uz.educentor.auth.auth.dto.TokenResponse;

public interface AuthService {

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(String refreshToken);

    void logout(String refreshToken);
}
