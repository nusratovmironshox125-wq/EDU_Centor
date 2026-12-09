package uz.educentor.learning.assignment.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.learning.assignment.dto.AssignmentRequest;
import uz.educentor.learning.assignment.dto.AssignmentResponse;
import uz.educentor.learning.assignment.entity.Assignment;

import java.util.UUID;

public interface AssignmentService {

    AssignmentResponse create(UUID groupId, AssignmentRequest request);

    AssignmentResponse update(UUID id, AssignmentRequest request);

    void delete(UUID id);

    AssignmentResponse get(UUID id);

    Page<AssignmentResponse> list(UUID groupId, Pageable pageable);

    /** Loads the assignment and checks that the caller may see its group. */
    Assignment getVisible(UUID id);

    /** Loads the assignment without access checks; for system jobs such as the quiz auto-submit. */
    Assignment getRequired(UUID id);

    /** Loads the assignment and checks that the caller is admin or the group's teacher. */
    Assignment getManaged(UUID id);

    static AssignmentResponse toResponse(Assignment a) {
        return new AssignmentResponse(a.getId(), a.getGroupId(), a.getTitle(), a.getDescription(), a.getType(),
                a.getDeadline(), a.getMaxScore(), a.getComponent());
    }
}
