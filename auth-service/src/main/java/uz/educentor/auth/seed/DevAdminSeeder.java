package uz.educentor.auth.seed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import uz.educentor.auth.user.dto.UserCreateRequest;
import uz.educentor.auth.user.repository.UserRepository;
import uz.educentor.auth.user.service.UserService;
import uz.educentor.common.security.Role;

/**
 * Creates the first admin in the dev and docker profiles when no admin exists yet.
 */
@Slf4j
@Component
@Profile({"dev", "docker"})
@RequiredArgsConstructor
public class DevAdminSeeder implements ApplicationRunner {

    private final SeedAdminProperties properties;
    private final UserRepository repository;
    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        if (repository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(properties.password())) {
            log.warn("No admin exists and SEED_ADMIN_PASSWORD is empty; admin not created");
            return;
        }
        userService.create(new UserCreateRequest(properties.fullName(), properties.phone(), properties.email(),
                properties.password(), Role.ADMIN));
        log.info("Seed admin created");
    }
}
