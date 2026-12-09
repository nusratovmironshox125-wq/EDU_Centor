package uz.educentor.learning.submission.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;
import uz.educentor.common.storage.FileStorage;
import uz.educentor.learning.assignment.entity.Assignment;
import uz.educentor.learning.assignment.entity.AssignmentType;
import uz.educentor.learning.assignment.service.AssignmentService;
import uz.educentor.learning.config.LearningProperties;
import uz.educentor.learning.grade.dto.GradeCommand;
import uz.educentor.learning.grade.dto.GradeResponse;
import uz.educentor.learning.grade.entity.GradeSourceType;
import uz.educentor.learning.grade.service.GradeService;
import uz.educentor.learning.grading.domain.Percent;
import uz.educentor.learning.messaging.LearningEventPublisher;
import uz.educentor.learning.submission.dto.GradeSubmissionRequest;
import uz.educentor.learning.submission.dto.StoredFile;
import uz.educentor.learning.submission.dto.SubmissionResponse;
import uz.educentor.learning.submission.entity.Submission;
import uz.educentor.learning.submission.repository.SubmissionRepository;
import uz.educentor.learning.submission.service.SubmissionService;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubmissionServiceImpl implements SubmissionService {

    private static final Set<String> LINK_SCHEMES = Set.of("http", "https");

    private final SubmissionRepository repository;
    private final AssignmentService assignments;
    private final GradeService grades;
    private final GroupDirectory groups;
    private final GroupAccessGuard access;
    private final UserDirectory users;
    private final CurrentUserProvider currentUser;
    private final FileStorage storage;
    private final LearningProperties properties;
    private final LearningEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public SubmissionResponse submit(UUID assignmentId, MultipartFile file, String text, String link) {
        AuthenticatedUser student = currentUser.current();
        Assignment assignment = assignments.getVisible(assignmentId);
        if (!student.hasRole(Role.STUDENT) || !groups.isActiveStudent(assignment.getGroupId(), student.id())) {
            throw new AccessDeniedException("Only active students of the group can submit");
        }
        Submission submission = new Submission();
        submission.setAssignmentId(assignmentId);
        submission.setStudentId(student.id());
        submission.setVersion(repository.lastVersion(assignmentId, student.id()) + 1);
        Instant now = Instant.now(clock);
        submission.setSubmittedAt(now);
        submission.setLate(now.isAfter(assignment.getDeadline()));
        fillContent(submission, assignment, file, text, link);
        Submission saved = repository.saveAndFlush(submission);
        events.submissionCreated(saved, assignment.getGroupId());
        return toResponse(saved, null, grades.gradesOfSource(GradeSourceType.ASSIGNMENT, assignmentId,
                List.of(student.id())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionResponse> list(UUID assignmentId, Boolean late, Boolean graded) {
        assignments.getManaged(assignmentId);
        List<Submission> latest = repository.findLatest(assignmentId);
        List<UUID> studentIds = latest.stream().map(Submission::getStudentId).toList();
        Map<UUID, GradeResponse> gradeByStudent = grades.gradesOfSource(GradeSourceType.ASSIGNMENT, assignmentId,
                studentIds);
        Map<UUID, UserProfile> profiles = users.findAll(studentIds);
        return latest.stream()
                .filter(s -> late == null || s.isLate() == late)
                .filter(s -> graded == null || gradeByStudent.containsKey(s.getStudentId()) == graded)
                .map(s -> toResponse(s, profiles.get(s.getStudentId()), gradeByStudent))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionResponse> mine(UUID assignmentId) {
        AuthenticatedUser student = currentUser.current();
        assignments.getVisible(assignmentId);
        Map<UUID, GradeResponse> grade = grades.gradesOfSource(GradeSourceType.ASSIGNMENT, assignmentId,
                List.of(student.id()));
        return repository.findByAssignmentIdAndStudentIdOrderByVersionAsc(assignmentId, student.id()).stream()
                .map(s -> toResponse(s, null, grade))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile file(UUID submissionId) {
        Submission submission = getRequired(submissionId);
        AuthenticatedUser user = currentUser.current();
        if (!user.id().equals(submission.getStudentId())) {
            assignments.getManaged(submission.getAssignmentId());
        }
        if (submission.getFileKey() == null) {
            throw new ResourceNotFoundException("Submission file", submissionId);
        }
        InputStream content = storage.download(submission.getFileKey());
        return new StoredFile(submission.getFileName(), submission.getContentType(), submission.getSizeBytes(),
                content);
    }

    @Override
    @Transactional
    public SubmissionResponse grade(UUID submissionId, GradeSubmissionRequest request) {
        Submission submission = getRequired(submissionId);
        Assignment assignment = assignments.getManaged(submission.getAssignmentId());
        if (request.score().compareTo(assignment.getMaxScore()) > 0) {
            throw new BusinessException("Score can not be above " + assignment.getMaxScore());
        }
        GradeResponse grade = grades.record(new GradeCommand(submission.getStudentId(), assignment.getGroupId(),
                assignment.getComponent(), GradeSourceType.ASSIGNMENT, assignment.getId(), assignment.getTitle(),
                Percent.of(request.score(), assignment.getMaxScore()), currentUser.current().id()));
        return toResponse(submission, users.findAll(List.of(submission.getStudentId())).get(submission.getStudentId()),
                Map.of(submission.getStudentId(), grade));
    }

    private void fillContent(Submission submission, Assignment assignment, MultipartFile file, String text,
                             String link) {
        switch (assignment.getType()) {
            case FILE -> storeFile(submission, file);
            case TEXT -> {
                if (!StringUtils.hasText(text)) {
                    throw new BusinessException("Text answer is required");
                }
                submission.setTextContent(text);
            }
            case LINK -> submission.setLink(validLink(link));
            case QUIZ -> throw new BusinessException("Quiz assignments are answered through quiz attempts");
        }
    }

    private void storeFile(Submission submission, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("File is required");
        }
        if (file.getSize() > properties.maxSubmissionSize().toBytes()) {
            throw new BusinessException("File is larger than " + properties.maxSubmissionSize().toMegabytes() + " MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !properties.allowedContentTypes().contains(contentType)) {
            throw new BusinessException("File type " + contentType + " is not allowed");
        }
        String key = "submissions/%s/%s/v%d-%s".formatted(submission.getAssignmentId(), submission.getStudentId(),
                submission.getVersion(), UUID.randomUUID());
        try (InputStream in = file.getInputStream()) {
            storage.upload(key, in, file.getSize(), contentType);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        submission.setFileKey(key);
        submission.setFileName(StringUtils.cleanPath(String.valueOf(file.getOriginalFilename())));
        submission.setContentType(contentType);
        submission.setSizeBytes(file.getSize());
    }

    private static String validLink(String link) {
        if (!StringUtils.hasText(link)) {
            throw new BusinessException("Link is required");
        }
        try {
            URI uri = URI.create(link.trim());
            if (uri.getScheme() == null || !LINK_SCHEMES.contains(uri.getScheme().toLowerCase())
                    || uri.getHost() == null) {
                throw new BusinessException("Link must be an http(s) URL");
            }
            return uri.toString();
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Link must be an http(s) URL");
        }
    }

    private Submission getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Submission", id));
    }

    private static SubmissionResponse toResponse(Submission s, UserProfile profile, Map<UUID, GradeResponse> grades) {
        GradeResponse grade = grades.get(s.getStudentId());
        return new SubmissionResponse(s.getId(), s.getAssignmentId(), s.getStudentId(),
                profile == null ? null : profile.getFullName(), s.getVersion(), s.getTextContent(), s.getLink(),
                s.getFileName(), s.getContentType(), s.getSizeBytes(), s.getSubmittedAt(), s.isLate(),
                grade == null ? null : grade.valuePercent());
    }
}
