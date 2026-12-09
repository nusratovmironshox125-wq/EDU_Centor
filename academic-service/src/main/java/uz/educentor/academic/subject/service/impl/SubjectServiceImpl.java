package uz.educentor.academic.subject.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.course.repository.CourseRepository;
import uz.educentor.academic.subject.dto.SubjectRequest;
import uz.educentor.academic.subject.dto.SubjectResponse;
import uz.educentor.academic.subject.entity.Subject;
import uz.educentor.academic.subject.repository.SubjectRepository;
import uz.educentor.academic.subject.service.SubjectService;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository repository;
    private final CourseRepository courses;

    @Override
    @Transactional
    public SubjectResponse create(SubjectRequest request) {
        if (repository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ConflictException("Subject already exists");
        }
        Subject subject = new Subject();
        apply(subject, request);
        return toResponse(repository.save(subject));
    }

    @Override
    @Transactional
    public SubjectResponse update(UUID id, SubjectRequest request) {
        Subject subject = getRequired(id);
        if (repository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ConflictException("Subject already exists");
        }
        apply(subject, request);
        return toResponse(subject);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Subject subject = getRequired(id);
        if (courses.existsBySubjectId(id)) {
            throw new ConflictException("Subject has courses");
        }
        repository.delete(subject);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SubjectResponse> search(String query, Pageable pageable) {
        String text = query == null ? "" : query.trim();
        return repository.findByNameContainingIgnoreCase(text, pageable).map(SubjectServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Subject getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject", id));
    }

    private static void apply(Subject subject, SubjectRequest request) {
        subject.setName(request.name().trim());
        subject.setDescription(request.description());
    }

    private static SubjectResponse toResponse(Subject subject) {
        return new SubjectResponse(subject.getId(), subject.getName(), subject.getDescription());
    }
}
