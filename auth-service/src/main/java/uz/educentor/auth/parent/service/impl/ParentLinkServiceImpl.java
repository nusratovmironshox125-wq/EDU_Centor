package uz.educentor.auth.parent.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.auth.messaging.UserEventPublisher;
import uz.educentor.auth.parent.entity.ParentStudent;
import uz.educentor.auth.parent.entity.ParentStudentId;
import uz.educentor.auth.parent.repository.ParentStudentRepository;
import uz.educentor.auth.parent.service.ParentLinkService;
import uz.educentor.auth.user.dto.UserResponse;
import uz.educentor.auth.user.entity.User;
import uz.educentor.auth.user.mapper.UserMapper;
import uz.educentor.auth.user.service.UserLookupService;
import uz.educentor.auth.user.policy.UserAccessPolicy;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.security.Role;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ParentLinkServiceImpl implements ParentLinkService {

    private final ParentStudentRepository repository;
    private final UserLookupService users;
    private final UserMapper mapper;
    private final UserEventPublisher events;
    private final UserAccessPolicy accessPolicy;
    private final Clock clock;

    @Override
    @Transactional
    public void link(UUID parentId, UUID studentId) {
        requireRole(users.getRequired(parentId), Role.PARENT);
        requireRole(users.getRequired(studentId), Role.STUDENT);
        ParentStudentId id = new ParentStudentId(parentId, studentId);
        if (repository.existsById(id)) {
            throw new ConflictException("Parent is already linked to this student");
        }
        repository.save(new ParentStudent(id, Instant.now(clock)));
        events.parentLinked(parentId, studentId);
    }

    @Override
    @Transactional
    public void unlink(UUID parentId, UUID studentId) {
        ParentStudentId id = new ParentStudentId(parentId, studentId);
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Parent link", parentId + "/" + studentId);
        }
        repository.deleteById(id);
        events.parentUnlinked(parentId, studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> children(UUID parentId) {
        accessPolicy.assertCanViewChildren(parentId);
        requireRole(users.getRequired(parentId), Role.PARENT);
        return repository.findStudentIds(parentId).stream()
                .map(users::getRequired)
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> childIds(UUID parentId) {
        return Set.copyOf(repository.findStudentIds(parentId));
    }

    private static void requireRole(User user, Role expected) {
        if (user.getRole() != expected) {
            throw new BusinessException("User " + user.getId() + " is not a " + expected);
        }
    }
}
