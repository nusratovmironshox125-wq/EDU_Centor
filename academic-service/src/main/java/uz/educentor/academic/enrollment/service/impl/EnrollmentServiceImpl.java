package uz.educentor.academic.enrollment.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.enrollment.dto.EnrollRequest;
import uz.educentor.academic.enrollment.dto.EnrollmentResponse;
import uz.educentor.academic.enrollment.dto.GroupStudentResponse;
import uz.educentor.academic.enrollment.entity.Enrollment;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;
import uz.educentor.academic.enrollment.repository.EnrollmentRepository;
import uz.educentor.academic.enrollment.service.EnrollmentService;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.academic.group.entity.GroupStatus;
import uz.educentor.academic.group.service.GroupCapacityService;
import uz.educentor.academic.group.service.GroupService;
import uz.educentor.academic.messaging.AcademicEventPublisher;
import uz.educentor.academic.policy.GroupAccessPolicy;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.Role;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository repository;
    private final GroupService groups;
    private final GroupCapacityService capacity;
    private final UserDirectory users;
    private final GroupAccessPolicy groupAccess;
    private final AcademicEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public EnrollmentResponse enroll(UUID groupId, EnrollRequest request) {
        Group group = groups.getRequired(groupId);
        if (group.getStatus() == GroupStatus.CLOSED) {
            throw new BusinessException("Group is closed");
        }
        users.requireActive(request.studentId(), Role.STUDENT);
        var existing = repository.findByGroupIdAndStudentId(groupId, request.studentId());
        if (existing.isPresent()) {
            if (existing.get().getStatus() == EnrollmentStatus.ACTIVE) {
                throw new ConflictException("Student is already in this group");
            }
            return changeStatus(existing.get(), EnrollmentStatus.ACTIVE);
        }
        capacity.reserveSeat(groupId);
        Enrollment enrollment = new Enrollment();
        enrollment.setGroup(group);
        enrollment.setStudentId(request.studentId());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setJoinedAt(request.joinedAt() != null ? request.joinedAt() : LocalDate.now(clock));
        Enrollment saved = repository.saveAndFlush(enrollment);
        events.enrollmentCreated(saved);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public EnrollmentResponse leave(UUID groupId, UUID studentId) {
        Enrollment enrollment = repository.findByGroupIdAndStudentId(groupId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", groupId + "/" + studentId));
        return changeStatus(enrollment, EnrollmentStatus.LEFT);
    }

    @Override
    @Transactional
    public EnrollmentResponse changeStatus(UUID enrollmentId, EnrollmentStatus status) {
        Enrollment enrollment = repository.findWithGroupById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));
        return changeStatus(enrollment, status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupStudentResponse> students(UUID groupId) {
        groupAccess.assertCanAccess(groupId);
        List<Enrollment> enrollments = repository.findByGroupIdOrderByJoinedAtAsc(groupId);
        Map<UUID, UserProfile> profiles = users.findAll(enrollments.stream().map(Enrollment::getStudentId).toList());
        return enrollments.stream()
                .map(e -> new GroupStudentResponse(e.getId(), e.getStudentId(),
                        profiles.containsKey(e.getStudentId()) ? profiles.get(e.getStudentId()).getFullName() : null,
                        e.getStatus(), e.getJoinedAt(), null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> activeStudentIds(UUID groupId) {
        return Set.copyOf(repository.findStudentIds(groupId, List.of(EnrollmentStatus.ACTIVE)));
    }

    private EnrollmentResponse changeStatus(Enrollment enrollment, EnrollmentStatus target) {
        EnrollmentStatus previous = enrollment.getStatus();
        if (previous == target) {
            return toResponse(enrollment);
        }
        UUID groupId = enrollment.getGroup().getId();
        if (target.holdsSeat()) {
            capacity.reserveSeat(groupId);
        } else if (previous.holdsSeat()) {
            capacity.releaseSeat(groupId);
        }
        enrollment.setStatus(target);
        enrollment.setLeftAt(target == EnrollmentStatus.LEFT ? LocalDate.now(clock) : null);
        events.enrollmentStatusChanged(enrollment, previous);
        return toResponse(enrollment);
    }

    private static EnrollmentResponse toResponse(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getId(), enrollment.getGroup().getId(), enrollment.getStudentId(),
                enrollment.getStatus(), enrollment.getJoinedAt(), enrollment.getLeftAt());
    }
}
