package uz.educentor.academic.group.dto;

import uz.educentor.academic.group.entity.GroupStatus;

import java.util.List;
import java.util.UUID;

public record GroupResponse(
        UUID id,
        UUID courseId,
        String courseName,
        UUID teacherId,
        String name,
        String room,
        int capacity,
        int enrolledCount,
        GroupStatus status,
        List<ScheduleSlot> schedule
) {
}
