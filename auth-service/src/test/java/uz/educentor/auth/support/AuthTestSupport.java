package uz.educentor.auth.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.repository.UserRepository;
import uz.educentor.common.security.Role;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Creates users directly in the database and logs them in through the real endpoint.
 */
public final class AuthTestSupport {

    public static final String PASSWORD = "secret-password";
    private static final AtomicInteger PHONE_SEQUENCE = new AtomicInteger(1_000_000);

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthTestSupport(MockMvc mockMvc, ObjectMapper objectMapper, UserRepository users,
                           PasswordEncoder passwordEncoder) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public User createUser(Role role) {
        User user = new User();
        user.setFullName(role.name().toLowerCase() + " user");
        user.setPhone(nextPhone());
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    public JsonNode login(String login, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("login", login, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    public String bearer(User user) throws Exception {
        return "Bearer " + login(user.getPhone(), PASSWORD).get("accessToken").asText();
    }

    public String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    public static String nextPhone() {
        return "+998" + (900_000_000 + PHONE_SEQUENCE.incrementAndGet());
    }

    public static String authHeader() {
        return HttpHeaders.AUTHORIZATION;
    }
}
