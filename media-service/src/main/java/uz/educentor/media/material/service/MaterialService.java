package uz.educentor.media.material.service;

import org.springframework.web.multipart.MultipartFile;
import uz.educentor.media.material.dto.MaterialFile;
import uz.educentor.media.material.dto.MaterialResponse;

import java.util.List;
import java.util.UUID;

public interface MaterialService {

    /** Staff of the group only. */
    MaterialResponse upload(UUID groupId, String title, UUID lessonId, MultipartFile file);

    /** Members of the group (staff, active students, their parents). */
    List<MaterialResponse> list(UUID groupId);

    MaterialFile download(UUID materialId);

    void delete(UUID materialId);
}
