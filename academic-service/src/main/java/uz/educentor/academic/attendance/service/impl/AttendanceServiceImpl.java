package uz.educentor.academic.attendance.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.attendance.domain.AttendanceRateCalculator;
import uz.educentor.academic.attendance.dto.AttendanceEntry;
import uz.educentor.academic.attendance.dto.AttendanceMarkRequest;
import uz.educentor.academic.attendance.dto.AttendanceResponse;
import uz.educentor.academic.attendance.dto.StudentAttendanceRecord;
import uz.educentor.academic.attendance.dto.StudentAttendanceResponse;
import uz.educentor.academic.attendance.entity.Attendance;
import uz.educentor.academic.attendance.entity.AttendanceStatus;
import uz.educentor.academic.attendance.repository.AttendanceRepository;
import uz.educentor.academic.attendance.service.AttendanceService;
import uz.educentor.academic.config.AttendanceProperties;
import uz.educentor.academic.enrollment.service.EnrollmentService;
import uz.educentor.academic.lesson.entity.Lesson;
import uz.educentor.academic.lesson.service.LessonService;
import uz.educentor.academic.messaging.AcademicEventPublisher;
import uz.educentor.academic.policy.StudentAccessPolicy;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.CurrentUserProvider;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository repository;
    private final LessonService lessons;
    private final EnrollmentService enrollments;
    private final UserDirectory users;
    private final StudentAccessPolicy studentAccess;
    private final CurrentUserProvider currentUser;
    private final AcademicEventPublisher events;
    private final AttendanceProperties properties;

    @Override
    @Transactional
    public List<AttendanceResponse> mark(UUID lessonId, AttendanceMarkRequest request) {
        Lesson lesson = lessons.getAccessible(lessonId);
        Set<UUID> members = enrollments.activeStudentIds(lesson.getGroup().getId());
        assertUniqueMembers(request.entries(), members);
        Map<UUID, Attendance> existing = repository.findByLessonId(lessonId).stream()
                .collect(Collectors.toMap(Attendance::getStudentId, Function.identity()));
        UUID markedBy = currentUser.current().id();
        for (AttendanceEntry entry : request.entries()) {
            Attendance attendance = existing.computeIfAbsent(entry.studentId(), id -> newAttendance(lesson, id));
            AttendanceStatus previous = attendance.getId() == null ? null : attendance.getStatus();
            if (previous == entry.status()) {
                continue;
            }
            attendance.setStatus(entry.status());
            attendance.setMarkedBy(markedBy);
            events.attendanceMarked(repository.save(attendance), lesson, previous);
        }
        return forLesson(lessonId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> forLesson(UUID lessonId) {
        lessons.getAccessible(lessonId);
        List<Attendance> marks = repository.findByLessonId(lessonId);
        Map<UUID, UserProfile> profiles = users.findAll(marks.stream().map(Attendance::getStudentId).toList());
        return marks.stream()
                .map(a -> new AttendanceResponse(a.getStudentId(),
                        profiles.containsKey(a.getStudentId()) ? profiles.get(a.getStudentId()).getFullName() : null,
                        a.getStatus()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentAttendanceResponse forStudent(UUID studentId, UUID groupId, LocalDate from, LocalDate to) {
        studentAccess.assertCanView(studentId);
        List<Attendance> marks = repository.findForStudent(studentId, groupId, from, to);
        var calculator = new AttendanceRateCalculator(properties.lateWeight());
        var summary = calculator.summarize(marks.stream().map(Attendance::getStatus).toList());
        var records = marks.stream()
                .map(a -> new StudentAttendanceRecord(a.getLesson().getId(), a.getLesson().getGroup().getId(),
                        a.getLesson().getLessonDate(), a.getLesson().getTopic(), a.getStatus()))
                .toList();
        return new StudentAttendanceResponse(studentId, summary, records);
    }

    private static void assertUniqueMembers(List<AttendanceEntry> entries, Set<UUID> members) {
        Set<UUID> seen = new HashSet<>();
        for (AttendanceEntry entry : entries) {
            if (!seen.add(entry.studentId())) {
                throw new BusinessException("Student " + entry.studentId() + " is listed twice");
            }
            if (!members.contains(entry.studentId())) {
                throw new BusinessException("Student " + entry.studentId() + " is not an active member of the group");
            }
        }
    }

    private static Attendance newAttendance(Lesson lesson, UUID studentId) {
        Attendance attendance = new Attendance();
        attendance.setLesson(lesson);
        attendance.setStudentId(studentId);
        return attendance;
    }
}
