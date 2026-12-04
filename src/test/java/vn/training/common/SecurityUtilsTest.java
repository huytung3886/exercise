package vn.training.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import vn.training.common.security.SecurityConfig;
import vn.training.common.security.SecurityUtils;

class SecurityUtilsTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName(
            "id, username lấy từ JWT của người đang gọi; chưa đăng nhập thì rỗng, auditor là system")
    void currentUser() {
        assertThat(SecurityUtils.getCurrentUsername()).isEmpty();
        assertThat(SecurityUtils.getAuditor()).isEqualTo(SecurityUtils.SYSTEM);

        Jwt jwt =
                Jwt.withTokenValue("token")
                        .header("alg", "HS256")
                        .subject("7")
                        .claim(SecurityConfig.USERNAME_CLAIM, "an")
                        .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(SecurityUtils.getCurrentUserId()).contains(7L);
        assertThat(SecurityUtils.getCurrentUsername()).contains("an");
        assertThat(SecurityUtils.getAuditor()).isEqualTo("7");
    }
}
