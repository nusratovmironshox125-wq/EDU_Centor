package uz.educentor.academic.subject.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.academic.subject.dto.SubjectRequest;
import uz.educentor.academic.subject.dto.SubjectResponse;
import uz.educentor.academic.subject.entity.Subject;

import java.util.UUID;

public interface SubjectService {

    SubjectResponse create(SubjectRequest request);

    SubjectResponse update(UUID id, SubjectRequest request);

    void delete(UUID id);

    Page<SubjectResponse> search(String query, Pageable pageable);

    Subject getRequired(UUID id);
}
