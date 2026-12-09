package uz.educentor.auth.user.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.auth.user.dto.UserCreateRequest;
import uz.educentor.auth.user.dto.UserResponse;
import uz.educentor.auth.user.dto.UserUpdateRequest;
import uz.educentor.common.security.Role;

import java.util.UUID;

public interface UserService {

    UserResponse create(UserCreateRequest request);

    UserResponse update(UUID id, UserUpdateRequest request);

    UserResponse setActive(UUID id, boolean active);

    UserResponse get(UUID id);

    UserResponse me();

    Page<UserResponse> search(Role role, Boolean active, String query, Pageable pageable);
}
