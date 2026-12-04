package vn.training.common.security;

import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import vn.training.common.config.AppProperties;

/**
 * Token để trong cookie HttpOnly giống viz-core, JS không đọc được nên XSS không lấy được token.
 * Access token gửi kèm mọi request (Path=/), refresh token chỉ gửi tới /auth/** (Path=/auth).
 */
@Component
public class AuthCookies {

    public static final String ACCESS_TOKEN = "training_at";
    public static final String REFRESH_TOKEN = "training_rt";

    private final boolean secure;

    public AuthCookies(AppProperties appProperties) {
        this.secure = appProperties.getSecurity().isCookieSecure();
    }

    public ResponseCookie accessToken(String token, Duration maxAge) {
        return cookie(ACCESS_TOKEN, token, "/", "Lax", maxAge);
    }

    public ResponseCookie refreshToken(String token, Duration maxAge) {
        return cookie(REFRESH_TOKEN, token, "/auth", "Strict", maxAge);
    }

    public ResponseCookie clearAccessToken() {
        return cookie(ACCESS_TOKEN, "", "/", "Lax", Duration.ZERO);
    }

    public ResponseCookie clearRefreshToken() {
        return cookie(REFRESH_TOKEN, "", "/auth", "Strict", Duration.ZERO);
    }

    private ResponseCookie cookie(
            String name, String value, String path, String sameSite, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .path(path)
                .sameSite(sameSite)
                .maxAge(maxAge)
                .build();
    }
}
