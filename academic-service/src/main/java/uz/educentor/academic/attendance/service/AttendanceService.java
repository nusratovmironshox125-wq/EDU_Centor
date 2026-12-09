package uz.educentor.academic.attendance.service;

import uz.educentor.academic.attendance.dto.AttendanceMarkRequest;
import uz.educentor.academic.attendance.dto.AttendanceResponse;
import uz.educentor.academic.attendance.dto.StudentAttendanceResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AttendanceService {

    List<AttendanceResponse> mark(UUID lessonId, AttendanceMarkRequest request);

    List<AttendanceResponse> forLesson(UUID lessonId);

    StudentAttendanceResponse forStudent(UUID studentId, UUID groupId, LocalDate from, LocalDate to);
}
