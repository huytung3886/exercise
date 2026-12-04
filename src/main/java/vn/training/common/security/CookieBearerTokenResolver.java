package vn.training.common.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

// Lấy token từ header Authorization (Postman, mobile), không có thì lấy từ cookie (trình duyệt)
public class CookieBearerTokenResolver implements BearerTokenResolver {

    private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();

    @Override
    public String resolve(HttpServletRequest request) {
        // bỏ qua /auth/**: cookie hết hạn không được chặn chính request đăng nhập, refresh
        if (request.getRequestURI().startsWith(request.getContextPath() + "/auth/")) {
            return null;
        }
        String token = headerResolver.resolve(request);
        if (token != null) {
            return token;
        }
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (AuthCookies.ACCESS_TOKEN.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
