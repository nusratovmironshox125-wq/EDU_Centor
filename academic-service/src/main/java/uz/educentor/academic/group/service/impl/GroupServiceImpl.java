package uz.educentor.academic.group.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.course.service.CourseService;
import uz.educentor.academic.group.dto.GroupRequest;
import uz.educentor.academic.group.dto.GroupResponse;
import uz.educentor.academic.group.dto.ScheduleRequest;
import uz.educentor.academic.group.dto.ScheduleSlot;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.academic.group.entity.GroupSchedule;
import uz.educentor.academic.group.entity.GroupStatus;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.academic.group.service.GroupService;
import uz.educentor.academic.group.specification.GroupSpecifications;
import uz.educentor.academic.messaging.AcademicEventPublisher;
import uz.educentor.academic.policy.GroupAccessPolicy;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.security.Role;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final GroupRepository repository;
    private final CourseService courses;
    private final UserDirectory users;
    private final GroupAccessPolicy accessPolicy;
    private final AcademicEventPublisher events;

    @Override
    @Transactional
    public GroupResponse create(GroupRequest request) {
        Group group = new Group();
        apply(group, request);
        Group saved = repository.save(group);
        events.groupCreated(saved);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public GroupResponse update(UUID id, GroupRequest request) {
        Group group = getRequired(id);
        int enrolled = repository.currentEnrolledCount(id);
        if (request.capacity() < enrolled) {
            throw new BusinessException("Capacity can not be below the " + enrolled + " enrolled students");
        }
        apply(group, request);
        events.groupUpdated(group);
        return toResponse(group);
    }

    @Override
    @Transactional
    public GroupResponse replaceSchedule(UUID id, ScheduleRequest request) {
        Group group = getRequired(id);
        group.getSchedule().clear();
        for (ScheduleSlot slot : request.slots()) {
            if (!slot.endTime().isAfter(slot.startTime())) {
                throw new BusinessException("End time must be after start time");
            }
            GroupSchedule entry = new GroupSchedule();
            entry.setGroup(group);
            entry.setWeekday(slot.weekday());
            entry.setStartTime(slot.startTime());
            entry.setEndTime(slot.endTime());
            group.getSchedule().add(entry);
        }
        return toResponse(repository.saveAndFlush(group));
    }

    @Override
    @Transactional(readOnly = true)
    public GroupResponse get(UUID id) {
        accessPolicy.assertCanAccess(id);
        return toResponse(getRequired(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroupResponse> search(UUID courseId, UUID teacherId, GroupStatus status, String query,
                                      Pageable pageable) {
        UUID effectiveTeacher = accessPolicy.restrictTeacherFilter(teacherId);
        return repository.findAll(GroupSpecifications.filter(courseId, effectiveTeacher, status, query), pageable)
                .map(GroupServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Group getRequired(UUID id) {
        return repository.findWithCourseById(id).orElseThrow(() -> new ResourceNotFoundException("Group", id));
    }

    private void apply(Group group, GroupRequest request) {
        users.requireActive(request.teacherId(), Role.TEACHER);
        group.setCourse(courses.getRequired(request.courseId()));
        group.setTeacherId(request.teacherId());
        group.setName(request.name().trim());
        group.setRoom(request.room());
        group.setCapacity(request.capacity());
        group.setStatus(request.status());
    }

    static GroupResponse toResponse(Group group) {
        return new GroupResponse(group.getId(), group.getCourse().getId(), group.getCourse().getName(),
                group.getTeacherId(), group.getName(), group.getRoom(), group.getCapacity(),
                group.getEnrolledCount(), group.getStatus(),
                group.getSchedule().stream()
                        .map(slot -> new ScheduleSlot(slot.getWeekday(), slot.getStartTime(), slot.getEndTime()))
                        .toList());
    }
}
