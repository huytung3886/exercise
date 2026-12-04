package vn.training.user.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.training.common.mapper.BeanMapper;
import vn.training.user.dto.ProfileRequest;
import vn.training.user.dto.ProfileResponse;
import vn.training.user.dto.UserRequest;
import vn.training.user.dto.UserResponse;
import vn.training.user.entity.User;
import vn.training.user.entity.UserProfile;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final BeanMapper beanMapper;

    public UserResponse toResponse(User user) {
        UserResponse response = beanMapper.map(user, UserResponse.class);
        response.setRoles(user.getRoles().stream().sorted().toList());
        return response;
    }

    public ProfileResponse toResponse(UserProfile profile) {
        return beanMapper.map(profile, ProfileResponse.class);
    }

    // fullName, enabled, roles. username không có setter nên không đổi; password do service mã hoá
    public void copyToEntity(UserRequest request, User user) {
        beanMapper.copy(request, user);
    }

    public void copyToEntity(ProfileRequest request, UserProfile profile) {
        beanMapper.copy(request, profile);
    }
}
