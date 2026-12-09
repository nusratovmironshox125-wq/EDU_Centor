package uz.educentor.learning.grade.dto;

import java.util.List;
import java.util.UUID;

public record StudentGradesResponse(UUID studentId, List<GroupGrades> groups) {

    public record GroupGrades(UUID groupId, String groupName, String courseName, FinalGradeResponse finalGrade,
                              List<GradeResponse> grades) {
    }
}
