package uz.educentor.academic.group.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.academic.group.service.GroupCapacityService;
import uz.educentor.common.exception.ConflictException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GroupCapacityServiceImpl implements GroupCapacityService {

    private final GroupRepository repository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveSeat(UUID groupId) {
        if (repository.reserveSeat(groupId) == 0) {
            throw new ConflictException("Group is full");
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseSeat(UUID groupId) {
        repository.releaseSeat(groupId);
    }
}
