package uz.educentor.learning.submission.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.learning.assignment.service.AssignmentUsage;
import uz.educentor.learning.submission.repository.SubmissionRepository;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class SubmissionAssignmentUsage implements AssignmentUsage {

    private final SubmissionRepository submissions;

    @Override
    public boolean isUsed(UUID assignmentId) {
        return submissions.existsByAssignmentId(assignmentId);
    }
}
