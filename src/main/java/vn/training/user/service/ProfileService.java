package vn.training.user.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.training.common.base.SoftDeleteEntity;
import vn.training.common.exception.BusinessException;
import vn.training.common.security.RolePermissions;
import vn.training.common.security.SecurityUtils;
import vn.training.common.util.VersionUtils;
import vn.training.user.dto.MeResponse;
import vn.training.user.dto.ProfileRequest;
import vn.training.user.dto.ProfileResponse;
import vn.training.user.entity.User;
import vn.training.user.entity.UserProfile;
import vn.training.user.mapper.UserMapper;
import vn.training.user.repository.UserProfileRepository;
import vn.training.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;
    private final RolePermissions rolePermissions;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public MeResponse getMe() {
        Long userId = SecurityUtils.requireCurrentUserId();
        User user =
                userRepository
                        .findByIdAndDeleted(userId, SoftDeleteEntity.NOT_DELETED)
                        .orElseThrow(() -> BusinessException.notFound("user", userId));

        MeResponse me = new MeResponse();
        me.setUserId(user.getId());
        me.setUsername(user.getUsername());
        me.setFullName(user.getFullName());
        me.setRoles(user.getRoles().stream().sorted().toList());
        me.setPermissions(rolePermissions.of(user.getRoles()).stream().toList());
        me.setProfile(userMapper.toResponse(findProfile(userId)));
        return me;
    }

    @Transactional
    public ProfileResponse updateMyProfile(String ifMatch, ProfileRequest request) {
        UserProfile profile = findProfile(SecurityUtils.requireCurrentUserId());
        VersionUtils.checkForUpdate(ifMatch, request.getVersion(), profile);

        Long oldVersion = profile.getVersion();
        userMapper.copyToEntity(request, profile);
        userProfileRepository.flush();
        if (Objects.equals(oldVersion, profile.getVersion())) {
            entityManager.lock(profile, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        }
        return userMapper.toResponse(profile);
    }

    private UserProfile findProfile(Long userId) {
        return userProfileRepository
                .findById(userId)
                .orElseThrow(() -> BusinessException.notFound("userProfile", userId));
    }
}
