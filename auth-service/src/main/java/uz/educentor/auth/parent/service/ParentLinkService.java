package uz.educentor.auth.parent.service;

import uz.educentor.auth.user.dto.UserResponse;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ParentLinkService {

    void link(UUID parentId, UUID studentId);

    void unlink(UUID parentId, UUID studentId);

    List<UserResponse> children(UUID parentId);

    Set<UUID> childIds(UUID parentId);
}
