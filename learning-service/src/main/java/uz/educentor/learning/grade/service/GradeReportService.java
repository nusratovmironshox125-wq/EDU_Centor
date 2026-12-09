package uz.educentor.learning.grade.service;

import uz.educentor.learning.grade.dto.GradebookResponse;
import uz.educentor.learning.grade.dto.StudentGradesResponse;

import java.util.UUID;

/**
 * Read models built from grades: the group gradebook and a student's grades with final grades.
 */
public interface GradeReportService {

    GradebookResponse gradebook(UUID groupId);

    StudentGradesResponse studentGrades(UUID studentId, UUID groupId);
}
