package uz.educentor.academic.course.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.course.domain.CourseWeightsValidator;
import uz.educentor.academic.course.dto.CourseRequest;
import uz.educentor.academic.course.dto.CourseResponse;
import uz.educentor.academic.course.entity.Course;
import uz.educentor.academic.course.entity.GradeComponent;
import uz.educentor.academic.course.repository.CourseRepository;
import uz.educentor.academic.course.service.CourseService;
import uz.educentor.academic.course.specification.CourseSpecifications;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.academic.gradingscheme.service.GradingSchemeService;
import uz.educentor.academic.messaging.AcademicEventPublisher;
import uz.educentor.academic.subject.service.SubjectService;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private static final int MONEY_SCALE = 2;

    private final CourseRepository repository;
    private final SubjectService subjects;
    private final GradingSchemeService gradingSchemes;
    private final GroupRepository groups;
    private final AcademicEventPublisher events;

    @Override
    @Transactional
    public CourseResponse create(CourseRequest request) {
        Course course = new Course();
        apply(course, request);
        return toResponse(repository.save(course));
    }

    @Override
    @Transactional
    public CourseResponse update(UUID id, CourseRequest request) {
        Course course = getRequired(id);
        apply(course, request);
        groups.findByCourseId(id).forEach(events::groupUpdated);
        return toResponse(course);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Course course = getRequired(id);
        if (groups.existsByCourseId(id)) {
            throw new ConflictException("Course has groups");
        }
        repository.delete(course);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse get(UUID id) {
        return toResponse(getRequired(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CourseResponse> search(UUID subjectId, String query, Pageable pageable) {
        return repository.findAll(CourseSpecifications.filter(subjectId, query), pageable)
                .map(CourseServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Course getRequired(UUID id) {
        return repository.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Course", id));
    }

    private void apply(Course course, CourseRequest request) {
        CourseWeightsValidator.validate(request.weights());
        course.setSubject(subjects.getRequired(request.subjectId()));
        course.setGradingScheme(gradingSchemes.getRequired(request.gradingSchemeId()));
        course.setName(request.name().trim());
        course.setWeights(new EnumMap<GradeComponent, BigDecimal>(request.weights()));
        course.setMonthlyPrice(request.monthlyPrice().setScale(MONEY_SCALE, RoundingMode.HALF_UP));
    }

    static CourseResponse toResponse(Course course) {
        return new CourseResponse(course.getId(), course.getSubject().getId(), course.getSubject().getName(),
                course.getName(), course.getGradingScheme().getId(), course.getGradingScheme().getCode(),
                course.getWeights(), course.getMonthlyPrice());
    }
}
