package uz.educentor.media.material.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.media.config.MediaConfig;
import uz.educentor.media.domain.UploadPolicy;
import uz.educentor.media.material.dto.MaterialFile;
import uz.educentor.media.material.dto.MaterialResponse;
import uz.educentor.media.material.entity.Material;
import uz.educentor.media.material.repository.MaterialRepository;
import uz.educentor.media.material.service.MaterialService;
import uz.educentor.media.storage.StoredObjects;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class MaterialServiceImpl implements MaterialService {

    private final MaterialRepository repository;
    private final GroupAccessGuard access;
    private final StoredObjects objects;
    private final UploadPolicy policy;

    public MaterialServiceImpl(MaterialRepository repository, GroupAccessGuard access, StoredObjects objects,
                               @Qualifier(MediaConfig.MATERIAL_POLICY) UploadPolicy policy) {
        this.repository = repository;
        this.access = access;
        this.objects = objects;
        this.policy = policy;
    }

    @Override
    @Transactional
    public MaterialResponse upload(UUID groupId, String title, UUID lessonId, MultipartFile file) {
        AuthenticatedUser staff = access.assertStaff(groupId);
        if (file == null) {
            throw new BusinessException("Material file is required");
        }
        policy.violation(file.getSize(), file.getContentType()).ifPresent(reason -> {
            throw new BusinessException(reason);
        });
        String fileName = StringUtils.cleanPath(String.valueOf(file.getOriginalFilename()));
        Material material = new Material();
        material.setGroupId(groupId);
        material.setLessonId(lessonId);
        material.setTitle(StringUtils.hasText(title) ? title.trim() : fileName);
        material.setFileName(fileName);
        material.setContentType(UploadPolicy.normalize(file.getContentType()));
        material.setSizeBytes(file.getSize());
        material.setUploadedBy(staff.id());
        material.setFileKey("materials/%s/%s".formatted(groupId, UUID.randomUUID()));
        objects.store(material.getFileKey(), file, material.getContentType());
        return toResponse(repository.save(material));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaterialResponse> list(UUID groupId) {
        access.assertViewer(groupId);
        return repository.findByGroupIdOrderByCreatedAtDesc(groupId).stream().map(MaterialServiceImpl::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MaterialFile download(UUID materialId) {
        Material material = getRequired(materialId);
        access.assertViewer(material.getGroupId());
        return new MaterialFile(material.getFileName(), material.getContentType(), material.getSizeBytes(),
                objects.open(material.getFileKey()));
    }

    @Override
    @Transactional
    public void delete(UUID materialId) {
        Material material = getRequired(materialId);
        access.assertStaff(material.getGroupId());
        repository.delete(material);
        objects.removeAfterCommit(material.getFileKey());
    }

    private Material getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Material", id));
    }

    private static MaterialResponse toResponse(Material m) {
        return new MaterialResponse(m.getId(), m.getGroupId(), m.getLessonId(), m.getTitle(), m.getFileName(),
                m.getContentType(), m.getSizeBytes(), m.getUploadedBy(), m.getCreatedAt());
    }
}
