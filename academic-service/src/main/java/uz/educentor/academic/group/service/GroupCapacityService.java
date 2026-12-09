package uz.educentor.academic.group.service;

import java.util.UUID;

/**
 * Seat bookkeeping for groups (BR-01). Enrollment uses this instead of touching the group repository.
 */
public interface GroupCapacityService {

    /**
     * @throws uz.educentor.common.exception.ConflictException when no seat is free
     */
    void reserveSeat(UUID groupId);

    void releaseSeat(UUID groupId);
}
