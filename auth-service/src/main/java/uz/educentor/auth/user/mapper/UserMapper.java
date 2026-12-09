package uz.educentor.auth.user.mapper;

import org.mapstruct.Mapper;
import uz.educentor.auth.user.dto.UserResponse;
import uz.educentor.auth.user.entity.User;

@Mapper
public interface UserMapper {

    UserResponse toResponse(User user);
}
