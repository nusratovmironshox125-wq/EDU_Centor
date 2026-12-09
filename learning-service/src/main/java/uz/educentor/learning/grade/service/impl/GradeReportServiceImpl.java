package uz.educentor.learning.grade.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.learning.grade.dto.FinalGradeResponse;
import uz.educentor.learning.grade.dto.GradebookResponse;
import uz.educentor.learning.grade.dto.StudentGradesResponse;
import uz.educentor.learning.grade.entity.Grade;
import uz.educentor.learning.grade.repository.GradeRepository;
import uz.educentor.learning.grade.service.GradeReportService;
import uz.educentor.learning.grading.domain.FinalGradeCalculator;
import uz.educentor.learning.grading.domain.FinalGradeCalculator.FinalGrade;
import uz.educentor.learning.grading.domain.GradeComponent;
import uz.educentor.learning.grading.domain.GradingSchemeRegistry;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GradeReportServiceImpl implements GradeReportService {

    private final GradeRepository grades;
    private final GroupDirectory groups;
    private final UserDirectory users;
    private final GroupAccessGuard access;
    private final FinalGradeCalculator calculator;
    private final GradingSchemeRegistry schemes;

    @Override
    @Transactional(readOnly = true)
    public GradebookResponse gradebook(UUID groupId) {
        access.assertStaff(groupId);
        GroupRef group = groups.requireGroup(groupId);
        Map<UUID, List<Grade>> byStudent = grades.findByGroupId(groupId).stream()
                .collect(Collectors.groupingBy(Grade::getStudentId));
        List<UUID> studentIds = new ArrayList<>(groups.activeStudentIds(groupId));
        byStudent.keySet().stream().filter(id -> !studentIds.contains(id)).forEach(studentIds::add);
        Map<UUID, UserProfile> profiles = users.findAll(studentIds);
        List<GradebookResponse.Row> rows = studentIds.stream()
                .map(id -> {
                    List<Grade> own = byStudent.getOrDefault(id, List.of());
                    UserProfile profile = profiles.get(id);
                    return new GradebookResponse.Row(id, profile == null ? null : profile.getFullName(), own.size(),
                            finalGrade(group, own));
                })
                .sorted((a, b) -> String.valueOf(a.fullName()).compareToIgnoreCase(String.valueOf(b.fullName())))
                .toList();
        return new GradebookResponse(groupId, group.getName(), group.getWeights(), rows);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentGradesResponse studentGrades(UUID studentId, UUID groupId) {
        access.assertCanViewStudent(studentId);
        List<Grade> all = groupId == null
                ? grades.findByStudentIdOrderByCreatedAtAsc(studentId)
                : grades.findByStudentIdAndGroupIdOrderByCreatedAtAsc(studentId, groupId);
        Map<UUID, List<Grade>> byGroup = all.stream()
                .collect(Collectors.groupingBy(Grade::getGroupId, LinkedHashMap::new, Collectors.toList()));
        List<StudentGradesResponse.GroupGrades> result = byGroup.entrySet().stream()
                .map(entry -> {
                    Optional<GroupRef> group = groups.findGroup(entry.getKey());
                    return new StudentGradesResponse.GroupGrades(entry.getKey(),
                            group.map(GroupRef::getName).orElse(null),
                            group.map(GroupRef::getCourseName).orElse(null),
                            group.map(g -> finalGrade(g, entry.getValue())).orElse(null),
                            entry.getValue().stream().map(GradeServiceImpl::toResponse).toList());
                })
                .toList();
        return new StudentGradesResponse(studentId, result);
    }

    private FinalGradeResponse finalGrade(GroupRef group, Collection<Grade> studentGrades) {
        Map<GradeComponent, List<BigDecimal>> percents = new EnumMap<>(GradeComponent.class);
        for (Grade grade : studentGrades) {
            percents.computeIfAbsent(grade.getComponent(), c -> new ArrayList<>()).add(grade.getValuePercent());
        }
        FinalGrade result = calculator.calculate(percents, weights(group));
        String display = result.percent()
                .map(percent -> schemes.get(group.getSchemeCode()).convert(percent, group.getSchemeConfig()).display())
                .orElse(null);
        return new FinalGradeResponse(group.getSchemeCode(), result.componentAverages(),
                result.percent().orElse(null), display);
    }

    private static Map<GradeComponent, BigDecimal> weights(GroupRef group) {
        Map<GradeComponent, BigDecimal> weights = new EnumMap<>(GradeComponent.class);
        for (GradeComponent component : GradeComponent.values()) {
            BigDecimal weight = group.getWeights().get(component.name());
            if (weight != null) {
                weights.put(component, weight);
            }
        }
        return weights;
    }
}
