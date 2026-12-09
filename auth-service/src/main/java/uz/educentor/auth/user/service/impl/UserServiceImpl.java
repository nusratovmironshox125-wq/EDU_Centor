package uz.educentor.auth.user.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import uz.educentor.auth.messaging.UserEventPublisher;
import uz.educentor.auth.token.service.RefreshTokenService;
import uz.educentor.auth.user.dto.UserCreateRequest;
import uz.educentor.auth.user.dto.UserResponse;
import uz.educentor.auth.user.dto.UserUpdateRequest;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.mapper.UserMapper;
import uz.educentor.auth.user.repository.UserRepository;
import uz.educentor.auth.user.service.UserLookupService;
import uz.educentor.auth.user.service.UserService;
import uz.educentor.auth.user.specification.UserSpecifications;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService, UserLookupService {

    private static final String USER = "User";

    private final UserRepository repository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final UserEventPublisher events;
    private final RefreshTokenService refreshTokens;
    private final CurrentUserProvider currentUser;

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String email = normalizeEmail(request.email());
        assertPhoneFree(request.phone(), null);
        assertEmailFree(email, null);
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        User saved = repository.save(user);
        events.userCreated(saved);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse update(UUID id, UserUpdateRequest request) {
        User user = getRequired(id);
        String email = normalizeEmail(request.email());
        assertPhoneFree(request.phone(), id);
        assertEmailFree(email, id);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setEmail(email);
        user.setRole(request.role());
        if (StringUtils.hasText(request.password())) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            refreshTokens.revokeAll(id);
        }
        events.userUpdated(user);
        return mapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse setActive(UUID id, boolean active) {
        User user = getRequired(id);
        if (user.isActive() != active) {
            user.setActive(active);
            if (!active) {
                refreshTokens.revokeAll(id);
            }
            events.userUpdated(user);
        }
        return mapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return mapper.toResponse(getRequired(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse me() {
        return get(currentUser.current().id());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> search(Role role, Boolean active, String query, Pageable pageable) {
        return repository.findAll(UserSpecifications.filter(role, active, query), pageable).map(mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByLogin(String login) {
        String trimmed = login.trim();
        return trimmed.contains("@")
                ? repository.findByEmailIgnoreCase(trimmed)
                : repository.findByPhone(trimmed);
    }

    @Override
    @Transactional(readOnly = true)
    public User getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(USER, id));
    }

    private void assertPhoneFree(String phone, UUID exceptId) {
        boolean taken = exceptId == null
                ? repository.existsByPhone(phone)
                : repository.existsByPhoneAndIdNot(phone, exceptId);
        if (taken) {
            throw new ConflictException("Phone is already registered");
        }
    }

    private void assertEmailFree(String email, UUID exceptId) {
        if (email == null) {
            return;
        }
        boolean taken = exceptId == null
                ? repository.existsByEmailIgnoreCase(email)
                : repository.existsByEmailIgnoreCaseAndIdNot(email, exceptId);
        if (taken) {
            throw new ConflictException("Email is already registered");
        }
    }

    private static String normalizeEmail(String email) {
        return StringUtils.hasText(email) ? email.trim().toLowerCase(Locale.ROOT) : null;
    }
}
