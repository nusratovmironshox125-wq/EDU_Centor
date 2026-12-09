package uz.educentor.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.auth.support.AuthTestSupport;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.repository.UserRepository;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ServiceIntegrationTest
@AutoConfigureMockMvc
class UserManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtTokenService jwtTokenService;

    private AuthTestSupport support;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        support = new AuthTestSupport(mockMvc, objectMapper, users, passwordEncoder);
        adminToken = support.bearer(support.createUser(Role.ADMIN));
    }

    @Test
    void create_asAdmin_returns201AndWritesUserCreatedEvent() throws Exception {
        String phone = AuthTestSupport.nextPhone();

        String body = mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(createBody(phone, Role.TEACHER))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.phone").value(phone))
                .andExpect(jsonPath("$.data.role").value("TEACHER"))
                .andReturn().getResponse().getContentAsString();

        String id = objectMapper.readTree(body).get("data").get("id").asText();
        Integer events = jdbc.queryForObject(
                "SELECT count(*) FROM auth.outbox_events WHERE event_type = 'user.created' AND message_key = ?",
                Integer.class, id);
        assertThat(events).isEqualTo(1);
    }

    @Test
    void create_duplicatePhone_returns409() throws Exception {
        User existing = support.createUser(Role.STUDENT);

        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(createBody(existing.getPhone(), Role.STUDENT))))
                .andExpect(status().isConflict());
    }

    @Test
    void create_invalidBody_returns400WithFieldErrors() throws Exception {
        Map<String, Object> body = createBody("12345", Role.STUDENT);
        body.put("password", "short");

        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(support.json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void create_asTeacher_returns403() throws Exception {
        String teacherToken = support.bearer(support.createUser(Role.TEACHER));

        mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(createBody(AuthTestSupport.nextPhone(), Role.STUDENT))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void search_withRoleFilterAndPaging_returnsOnlyThatRole() throws Exception {
        support.createUser(Role.PARENT);
        support.createUser(Role.PARENT);

        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, adminToken)
                        .param("role", "PARENT").param("size", "1").param("sort", "fullName,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.content[0].role").value("PARENT"))
                .andExpect(jsonPath("$.data.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void search_asStudent_returns403() throws Exception {
        String studentToken = support.bearer(support.createUser(Role.STUDENT));

        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_changesFieldsAndKeepsLogin() throws Exception {
        User student = support.createUser(Role.STUDENT);
        Map<String, Object> body = createBody(student.getPhone(), Role.STUDENT);
        body.put("fullName", "Renamed Student");
        body.remove("password");

        mockMvc.perform(put("/api/v1/users/{id}", student.getId()).header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(support.json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Renamed Student"));

        support.login(student.getPhone(), AuthTestSupport.PASSWORD);
    }

    @Test
    void setActive_false_blocksLoginAndRevokesRefreshTokens() throws Exception {
        User student = support.createUser(Role.STUDENT);
        String refreshToken = support.login(student.getPhone(), AuthTestSupport.PASSWORD)
                .get("refreshToken").asText();

        mockMvc.perform(patch("/api/v1/users/{id}/active", student.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(support.json(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void get_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/users/{id}", java.util.UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void parentLink_linkListUnlink_andTokenCarriesChildren() throws Exception {
        User parent = support.createUser(Role.PARENT);
        User student = support.createUser(Role.STUDENT);

        mockMvc.perform(post("/api/v1/users/{p}/children/{s}", parent.getId(), student.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/{p}/children/{s}", parent.getId(), student.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isConflict());

        String parentToken = support.bearer(parent);
        assertThat(jwtTokenService.parse(parentToken.substring("Bearer ".length())).children())
                .containsExactly(student.getId());
        mockMvc.perform(get("/api/v1/users/{p}/children", parent.getId())
                        .header(HttpHeaders.AUTHORIZATION, parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(student.getId().toString()));

        mockMvc.perform(delete("/api/v1/users/{p}/children/{s}", parent.getId(), student.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void parentLink_studentAsParent_returns400() throws Exception {
        User student = support.createUser(Role.STUDENT);
        User other = support.createUser(Role.STUDENT);

        mockMvc.perform(post("/api/v1/users/{p}/children/{s}", student.getId(), other.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void children_ofAnotherParent_returns403() throws Exception {
        User parent = support.createUser(Role.PARENT);
        User otherParent = support.createUser(Role.PARENT);

        mockMvc.perform(get("/api/v1/users/{p}/children", parent.getId())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(otherParent)))
                .andExpect(status().isForbidden());
    }

    private static Map<String, Object> createBody(String phone, Role role) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", "New Person");
        body.put("phone", phone);
        body.put("password", "strong-password");
        body.put("role", role.name());
        return body;
    }
}
