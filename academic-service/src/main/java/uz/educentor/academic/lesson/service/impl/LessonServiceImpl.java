package uz.educentor.academic.lesson.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.group.service.GroupService;
import uz.educentor.academic.lesson.dto.LessonRequest;
import uz.educentor.academic.lesson.dto.LessonResponse;
import uz.educentor.academic.lesson.entity.Lesson;
import uz.educentor.academic.lesson.repository.LessonRepository;
import uz.educentor.academic.lesson.service.LessonService;
import uz.educentor.academic.policy.GroupAccessPolicy;
import uz.educentor.common.exception.ResourceNotFoundException;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LessonServiceImpl implements LessonService {

    private final LessonRepository repository;
    private final GroupService groups;
    private final GroupAccessPolicy groupAccess;

    @Override
    @Transactional
    public LessonResponse create(UUID groupId, LessonRequest request) {
        groupAccess.assertCanAccess(groupId);
        Lesson lesson = new Lesson();
        lesson.setGroup(groups.getRequired(groupId));
        apply(lesson, request);
        return toResponse(repository.save(lesson));
    }

    @Override
    @Transactional
    public LessonResponse update(UUID lessonId, LessonRequest request) {
        Lesson lesson = getAccessible(lessonId);
        apply(lesson, request);
        return toResponse(lesson);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LessonResponse> list(UUID groupId, LocalDate from, LocalDate to, Pageable pageable) {
        groupAccess.assertCanAccess(groupId);
        return repository.search(groupId, from, to, pageable).map(LessonServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Lesson getAccessible(UUID lessonId) {
        Lesson lesson = repository.findWithGroupById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson", lessonId));
        groupAccess.assertCanAccess(lesson.getGroup().getId());
        return lesson;
    }

    private static void apply(Lesson lesson, LessonRequest request) {
        lesson.setLessonDate(request.lessonDate());
        lesson.setTopic(request.topic().trim());
    }

    private static LessonResponse toResponse(Lesson lesson) {
        return new LessonResponse(lesson.getId(), lesson.getGroup().getId(), lesson.getLessonDate(),
                lesson.getTopic());
    }
}
