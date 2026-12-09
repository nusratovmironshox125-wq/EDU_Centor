package uz.educentor.academic.enrollment.service;

import uz.educentor.academic.enrollment.dto.EnrollRequest;
import uz.educentor.academic.enrollment.dto.EnrollmentResponse;
import uz.educentor.academic.enrollment.dto.GroupStudentResponse;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface EnrollmentService {

    EnrollmentResponse enroll(UUID groupId, EnrollRequest request);

    EnrollmentResponse leave(UUID groupId, UUID studentId);

    EnrollmentResponse changeStatus(UUID enrollmentId, EnrollmentStatus status);

    List<GroupStudentResponse> students(UUID groupId);

    Set<UUID> activeStudentIds(UUID groupId);
}
