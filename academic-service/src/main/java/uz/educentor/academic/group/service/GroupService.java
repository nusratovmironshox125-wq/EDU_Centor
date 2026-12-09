package uz.educentor.academic.group.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.academic.group.dto.GroupRequest;
import uz.educentor.academic.group.dto.GroupResponse;
import uz.educentor.academic.group.dto.ScheduleRequest;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.academic.group.entity.GroupStatus;

import java.util.UUID;

public interface GroupService {

    GroupResponse create(GroupRequest request);

    GroupResponse update(UUID id, GroupRequest request);

    GroupResponse replaceSchedule(UUID id, ScheduleRequest request);

    GroupResponse get(UUID id);

    Page<GroupResponse> search(UUID courseId, UUID teacherId, GroupStatus status, String query, Pageable pageable);

    Group getRequired(UUID id);
}
