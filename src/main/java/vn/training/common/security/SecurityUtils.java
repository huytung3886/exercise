package vn.training.common.security;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class SecurityUtils {

    public static final String SYSTEM = "system";

    private SecurityUtils() {}

    // id user lấy từ claim sub của JWT
    public static Optional<Long> getCurrentUserId() {
        return currentJwt().map(jwt -> Long.valueOf(jwt.getToken().getSubject()));
    }

    public static Long requireCurrentUserId() {
        return getCurrentUserId().orElseThrow(() -> new IllegalStateException("Chưa đăng nhập"));
    }

    // username lấy từ claim của JWT, không phải query DB (vd ghi tên người thao tác vào log)
    public static Optional<String> getCurrentUsername() {
        return currentJwt()
                .map(jwt -> jwt.getToken().getClaimAsString(SecurityConfig.USERNAME_CLAIM));
    }

    // giá trị ghi vào created_by, last_modified_by, deleted_by
    public static String getAuditor() {
        return getCurrentUserId().map(String::valueOf).orElse(SYSTEM);
    }

    // job chạy nền, test không đăng nhập thì không có
    private static Optional<JwtAuthenticationToken> currentJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken jwt
                ? Optional.of(jwt)
                : Optional.empty();
    }
}
