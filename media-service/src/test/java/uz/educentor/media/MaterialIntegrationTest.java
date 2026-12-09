package uz.educentor.media;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import uz.educentor.common.security.Role;
import uz.educentor.common.storage.InMemoryFileStorage;
import uz.educentor.media.material.repository.MaterialRepository;
import uz.educentor.media.support.MediaIntegrationTest;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MaterialIntegrationTest extends MediaIntegrationTest {

    private static final byte[] PDF = "%PDF-1.7 lesson".getBytes();

    @Autowired
    private InMemoryFileStorage storage;
    @Autowired
    private MaterialRepository materials;

    private UUID teacher;
    private UUID groupId;
    private UUID student;

    @BeforeEach
    void setUpGroup() {
        teacher = user(Role.TEACHER);
        groupId = group(teacher);
        student = user(Role.STUDENT);
        enroll(groupId, student, "ACTIVE");
    }

    @Test
    void upload_listAndDownload_byMembers() throws Exception {
        UUID materialId = id(mockMvc.perform(upload(url(), bearer(teacher, Role.TEACHER), pdf("lesson-1.pdf"),
                        Map.of("title", "Lesson 1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Lesson 1"))
                .andExpect(jsonPath("$.data.contentType").value("application/pdf"))
                .andReturn());

        mockMvc.perform(get(url()).header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(materialId.toString()));
        UUID parent = user(Role.PARENT);
        mockMvc.perform(get(url()).header(HttpHeaders.AUTHORIZATION, bearer(parent, Role.PARENT, Set.of(student))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/materials/{id}/download", materialId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void outsiders_get403() throws Exception {
        UUID materialId = id(mockMvc.perform(upload(url(), bearer(teacher, Role.TEACHER), pdf("a.pdf"), Map.of()))
                .andExpect(status().isCreated()).andReturn());
        UUID outsider = user(Role.STUDENT);
        UUID otherTeacher = user(Role.TEACHER);
        UUID leftStudent = user(Role.STUDENT);
        enroll(groupId, leftStudent, "LEFT");

        mockMvc.perform(get(url()).header(HttpHeaders.AUTHORIZATION, bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/materials/{id}/download", materialId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(url()).header(HttpHeaders.AUTHORIZATION, bearer(leftStudent, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(upload(url(), bearer(otherTeacher, Role.TEACHER), pdf("b.pdf"), Map.of()))
                .andExpect(status().isForbidden());
        mockMvc.perform(upload(url(), bearer(student, Role.STUDENT), pdf("c.pdf"), Map.of()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/materials/{id}", materialId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void upload_over50MbOrWrongType_isRefused() throws Exception {
        long before = materials.count();
        byte[] tooLarge = new byte[50 * 1024 * 1024 + 1];
        mockMvc.perform(upload(url(), bearer(teacher, Role.TEACHER),
                        new MockMultipartFile("file", "big.pdf", "application/pdf", tooLarge), Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Material file is larger than 50 MB"));
        mockMvc.perform(upload(url(), bearer(teacher, Role.TEACHER),
                        new MockMultipartFile("file", "virus.exe", "application/x-msdownload", new byte[10]), Map.of()))
                .andExpect(status().isBadRequest());
        assertThat(materials.count()).isEqualTo(before);
    }

    @Test
    void delete_removesRowAndFile() throws Exception {
        MvcResult created = mockMvc.perform(upload(url(), bearer(teacher, Role.TEACHER), pdf("x.pdf"), Map.of()))
                .andExpect(status().isCreated()).andReturn();
        UUID materialId = id(created);
        String key = materials.findById(materialId).orElseThrow().getFileKey();
        assertThat(storage.contains(key)).isTrue();

        mockMvc.perform(delete("/api/v1/materials/{id}", materialId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacher, Role.TEACHER)))
                .andExpect(status().isNoContent());

        assertThat(materials.findById(materialId)).isEmpty();
        assertThat(storage.contains(key)).isFalse();
    }

    private String url() {
        return "/api/v1/groups/" + groupId + "/materials";
    }

    private static MockMultipartFile pdf(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }
}
