package uz.educentor.insight.assignment.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.insight.assignment.dto.AssignmentFact;
import uz.educentor.insight.assignment.dto.SubmissionFact;
import uz.educentor.insight.assignment.repository.AssignmentRepository;
import uz.educentor.insight.assignment.service.AssignmentInsightService;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentInsightServiceImpl implements AssignmentInsightService {

    private final AssignmentRepository repository;

    @Override
    @Transactional
    public void applyAssignment(AssignmentFact fact) {
        repository.upsertAssignment(fact);
    }

    @Override
    @Transactional
    public void applySubmission(SubmissionFact fact) {
        repository.addSubmission(fact);
    }

    @Override
    @Transactional(readOnly = true)
    public int overdueUnsubmitted(UUID studentId, UUID groupId, Instant since, Instant now, Set<UUID> graded) {
        return (int) repository.overdueWithoutSubmission(studentId, groupId, since, now).stream()
                .filter(id -> !graded.contains(id)).count();
    }
}
