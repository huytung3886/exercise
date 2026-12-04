package vn.training.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.training.common.dto.SearchRequest;
import vn.training.common.enums.ErrorCode;
import vn.training.common.enums.Role;
import vn.training.common.exception.BusinessException;
import vn.training.common.util.SpecUtils;
import vn.training.support.IntegrationTest;
import vn.training.user.dto.UserFilter;
import vn.training.user.dto.UserResponse;
import vn.training.user.entity.User;
import vn.training.user.mapper.UserMapper;
import vn.training.user.repository.UserProfileRepository;
import vn.training.user.repository.UserRepository;
import vn.training.user.service.UserService;

// Hook scope() của BaseCrudService: luôn áp, client không gửi filters cũng không thoát được
class BaseCrudScopeTest extends IntegrationTest {

    @Autowired private AutowireCapableBeanFactory beanFactory;

    // phạm vi ví dụ: chỉ thấy user đang hoạt động
    static class EnabledUserService extends UserService {
        EnabledUserService(
                UserRepository userRepository,
                UserProfileRepository userProfileRepository,
                UserMapper userMapper,
                PasswordEncoder passwordEncoder) {
            super(userRepository, userProfileRepository, userMapper, passwordEncoder);
        }

        @Override
        protected Specification<User> scope() {
            return SpecUtils.equal("enabled", true);
        }
    }

    @Test
    @DisplayName(
            "scope(): search không gửi filters vẫn bị lọc; xem, khôi phục bản ngoài phạm vi 404")
    void scopeAlwaysApplies() {
        // tạo bean ngay trong context của test (có transaction), không thêm bean vào context chung
        UserService service = beanFactory.createBean(EnabledUserService.class);
        createUser("an", Role.MEMBER);
        User binh = createUser("binh", Role.MEMBER);
        binh.setEnabled(false);
        userRepository.save(binh);

        assertThat(service.search(new SearchRequest<UserFilter>()).getData())
                .extracting(UserResponse::getUsername)
                .containsExactly("an");
        assertThatThrownBy(() -> service.getById(binh.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DATA_NOT_FOUND);

        jdbcTemplate.update("UPDATE app_user SET deleted = id WHERE id = ?", binh.getId());
        assertThatThrownBy(() -> service.restore(binh.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DATA_NOT_FOUND);
    }
}
