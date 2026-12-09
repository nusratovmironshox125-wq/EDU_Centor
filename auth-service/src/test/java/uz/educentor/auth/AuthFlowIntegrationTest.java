package uz.educentor.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.auth.support.AuthTestSupport;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.repository.UserRepository;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ServiceIntegrationTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtTokenService jwtTokenService;

    private AuthTestSupport support;

    @BeforeEach
    void setUp() {
        support = new AuthTestSupport(mockMvc, objectMapper, users, passwordEncoder);
    }

    @Test
    void login_validPhoneAndPassword_returnsTokensForUser() throws Exception {
        User teacher = support.createUser(Role.TEACHER);

        JsonNode tokens = support.login(teacher.getPhone(), AuthTestSupport.PASSWORD);

        AuthenticatedUser parsed = jwtTokenService.parse(tokens.get("accessToken").asText());
        assertThat(parsed.id()).isEqualTo(teacher.getId());
        assertThat(parsed.role()).isEqualTo(Role.TEACHER);
        assertThat(tokens.get("refreshToken").asText()).isNotBlank();
        assertThat(tokens.get("expiresIn").asLong()).isEqualTo(900);
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        User student = support.createUser(Role.STUDENT);

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(Map.of("login", student.getPhone(), "password", "wrong-pass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void login_inactiveUser_returns401() throws Exception {
        User student = support.createUser(Role.STUDENT);
        student.setActive(false);
        users.saveAndFlush(student);

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(Map.of("login", student.getPhone(), "password", AuthTestSupport.PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_validToken_returnsNewPairAndOldTokenStopsWorking() throws Exception {
        User student = support.createUser(Role.STUDENT);
        String firstRefresh = support.login(student.getPhone(), AuthTestSupport.PASSWORD).get("refreshToken").asText();

        String secondRefresh = refresh(firstRefresh, 200).get("data").get("refreshToken").asText();

        assertThat(secondRefresh).isNotEqualTo(firstRefresh);
        refresh(firstRefresh, 401);
    }

    @Test
    void refresh_reusedRevokedToken_revokesWholeFamily() throws Exception {
        User student = support.createUser(Role.STUDENT);
        String stolen = support.login(student.getPhone(), AuthTestSupport.PASSWORD).get("refreshToken").asText();
        String legitimate = refresh(stolen, 200).get("data").get("refreshToken").asText();

        refresh(stolen, 401);

        refresh(legitimate, 401);
    }

    @Test
    void logout_thenRefresh_returns401() throws Exception {
        User admin = support.createUser(Role.ADMIN);
        JsonNode tokens = support.login(admin.getPhone(), AuthTestSupport.PASSWORD);
        String refreshToken = tokens.get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("accessToken").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isNoContent());

        refresh(refreshToken, 401);
    }

    @Test
    void me_withToken_returnsOwnProfile() throws Exception {
        User parent = support.createUser(Role.PARENT);

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, support.bearer(parent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(parent.getId().toString()))
                .andExpect(jsonPath("$.data.role").value("PARENT"));
    }

    @Test
    void me_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    private JsonNode refresh(String refreshToken, int expectedStatus) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(Map.of("refreshToken", refreshToken))))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }
}
