package uz.educentor.learning.grade.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.learning.grade.dto.GradeCommand;
import uz.educentor.learning.grade.dto.GradeHistoryResponse;
import uz.educentor.learning.grade.dto.GradeResponse;
import uz.educentor.learning.grade.dto.ManualGradeRequest;
import uz.educentor.learning.grade.entity.Grade;
import uz.educentor.learning.grade.entity.GradeHistory;
import uz.educentor.learning.grade.entity.GradeSourceType;
import uz.educentor.learning.grade.repository.GradeHistoryRepository;
import uz.educentor.learning.grade.repository.GradeRepository;
import uz.educentor.learning.grade.service.GradeService;
import uz.educentor.learning.grading.domain.GradeComponent;
import uz.educentor.learning.grading.domain.Percent;
import uz.educentor.learning.messaging.LearningEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GradeServiceImpl implements GradeService {

    private final GradeRepository grades;
    private final GradeHistoryRepository history;
    private final GroupDirectory groups;
    private final GroupAccessGuard access;
    private final LearningEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public GradeResponse record(GradeCommand command) {
        BigDecimal value = Percent.normalize(command.valuePercent());
        Grade grade = grades.findByStudentIdAndSourceTypeAndSourceId(command.studentId(), command.sourceType(),
                command.sourceId()).orElseGet(() -> newGrade(command));
        BigDecimal previous = grade.getId() == null ? null : grade.getValuePercent();
        grade.setTitle(command.title());
        grade.setComponent(command.component());
        if (previous != null && previous.compareTo(value) == 0) {
            return toResponse(grades.save(grade));
        }
        grade.setValuePercent(value);
        grade.setGradedBy(command.gradedBy());
        Grade saved = grades.saveAndFlush(grade);
        GradeHistory change = new GradeHistory();
        change.setGradeId(saved.getId());
        change.setOldValue(previous);
        change.setNewValue(value);
        change.setChangedBy(command.gradedBy());
        change.setChangedAt(Instant.now(clock));
        history.save(change);
        events.gradeAssigned(saved, previous);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public GradeResponse recordManual(UUID groupId, ManualGradeRequest request) {
        AuthenticatedUser teacher = access.assertStaff(groupId);
        if (!groups.isActiveStudent(groupId, request.studentId())) {
            throw new BusinessException("Student " + request.studentId() + " is not an active member of the group");
        }
        GradeComponent component = request.component() == null ? GradeComponent.EXAM : request.component();
        if (component == GradeComponent.QUIZ) {
            throw new BusinessException("Quiz grades come from quiz attempts");
        }
        return record(new GradeCommand(request.studentId(), groupId, component, GradeSourceType.MANUAL,
                UUID.randomUUID(), request.title().trim(), request.valuePercent(), teacher.id()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GradeHistoryResponse> history(UUID gradeId) {
        Grade grade = grades.findById(gradeId).orElseThrow(() -> new ResourceNotFoundException("Grade", gradeId));
        access.assertStaff(grade.getGroupId());
        return history.findByGradeIdOrderByChangedAtAsc(gradeId).stream()
                .map(h -> new GradeHistoryResponse(h.getOldValue(), h.getNewValue(), h.getChangedBy(),
                        h.getChangedAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, GradeResponse> gradesOfSource(GradeSourceType sourceType, UUID sourceId,
                                                   Collection<UUID> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        return grades.findBySourceTypeAndSourceIdAndStudentIdIn(sourceType, sourceId, studentIds).stream()
                .map(GradeServiceImpl::toResponse)
                .collect(Collectors.toMap(GradeResponse::studentId, Function.identity()));
    }

    private static Grade newGrade(GradeCommand command) {
        Grade grade = new Grade();
        grade.setStudentId(command.studentId());
        grade.setGroupId(command.groupId());
        grade.setSourceType(command.sourceType());
        grade.setSourceId(command.sourceId());
        return grade;
    }

    static GradeResponse toResponse(Grade grade) {
        return new GradeResponse(grade.getId(), grade.getStudentId(), grade.getGroupId(), grade.getComponent(),
                grade.getSourceType(), grade.getSourceId(), grade.getTitle(), grade.getValuePercent(),
                grade.getGradedBy(), grade.getUpdatedAt());
    }
}
