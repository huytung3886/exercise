package vn.training.user.service;

import jakarta.persistence.criteria.Join;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.training.common.base.BaseCrudService;
import vn.training.common.base.SoftDeleteEntity;
import vn.training.common.base.SortWhitelist;
import vn.training.common.enums.ErrorCode;
import vn.training.common.enums.Role;
import vn.training.common.exception.BusinessException;
import vn.training.common.security.SecurityUtils;
import vn.training.common.util.SpecUtils;
import vn.training.user.dto.UserFilter;
import vn.training.user.dto.UserRequest;
import vn.training.user.dto.UserResponse;
import vn.training.user.entity.User;
import vn.training.user.entity.UserProfile;
import vn.training.user.mapper.UserMapper;
import vn.training.user.repository.UserProfileRepository;
import vn.training.user.repository.UserRepository;

@Slf4j
@Service
public class UserService extends BaseCrudService<User, UserFilter, UserRequest, UserResponse> {

    private static final SortWhitelist SORT_WHITELIST =
            SortWhitelist.of("username", "fullName", "createdDate")
                    .defaultSort(Sort.by("username"));
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder) {
        super(userRepository, "user");
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    protected Specification<User> buildFilter(UserFilter filter) {
        Specification<User> spec =
                SpecUtils.<User>like(filter.getKeyword(), "username", "fullName")
                        .and(SpecUtils.equal("enabled", filter.getEnabled()));
        if (filter.getRole() != null) {
            spec = spec.and(hasRole(filter.getRole()));
        }
        return spec;
    }

    @Override
    protected SortWhitelist sortWhitelist() {
        return SORT_WHITELIST;
    }

    @Override
    protected void validate(UserRequest request, User current) {
        // @Size đếm ký tự, BCrypt giới hạn 72 byte: "ệ" x 25 qua @Size nhưng encode() ném lỗi (500)
        if (request.getPassword() != null
                && request.getPassword().getBytes(StandardCharsets.UTF_8).length
                        > BCRYPT_MAX_BYTES) {
            throw new BusinessException(
                            ErrorCode.VALIDATION_FAILED, "user.passwordTooLong", BCRYPT_MAX_BYTES)
                    .field("password");
        }
        if (current == null) {
            if (userRepository.existsByUsernameAndDeleted(
                    request.getUsername(), SoftDeleteEntity.NOT_DELETED)) {
                throw new BusinessException(
                                ErrorCode.DATA_DUPLICATED,
                                "user.usernameTaken",
                                request.getUsername())
                        .field("username");
            }
            if (!StringUtils.hasText(request.getPassword())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "user.passwordRequired")
                        .field("password");
            }
        } else if (!current.getUsername().equals(request.getUsername())) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE, "field.immutable", "username")
                    .field("username");
        }
    }

    @Override
    protected User newEntity(UserRequest request) {
        return new User(request.getUsername());
    }

    @Override
    protected void copyToEntity(UserRequest request, User user) {
        userMapper.copyToEntity(request, user);
        if (StringUtils.hasText(request.getPassword())) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
    }

    // user nào cũng có 1 profile, tạo luôn lúc tạo user
    @Override
    protected void afterCreate(User user) {
        userProfileRepository.save(new UserProfile(user));
    }

    @Override
    protected void beforeDelete(User user) {
        if (user.getId().equals(SecurityUtils.getCurrentUserId().orElse(null))) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE, "user.deleteSelf");
        }
    }

    @Override
    protected UserResponse toResponse(User user) {
        return userMapper.toResponse(user);
    }

    @Transactional
    public void createAdminIfMissing(String username, String password) {
        if (userRepository.existsByUsernameAndDeleted(username, SoftDeleteEntity.NOT_DELETED)) {
            return;
        }
        User admin = new User(username);
        admin.setFullName("Administrator");
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.getRoles().add(Role.ADMIN);
        userRepository.save(admin);
        userProfileRepository.save(new UserProfile(admin));
        log.info("Created admin account '{}'", username);
    }

    private static Specification<User> hasRole(Role role) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<User, Role> roles = root.join("roles");
            return cb.equal(roles, role);
        };
    }
}
