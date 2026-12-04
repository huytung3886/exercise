package vn.training.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.ProblemDetailFactory;

// Lỗi 401/403 của Spring Security trả cùng dạng ProblemDetail với các lỗi khác.
// 0410 chưa đăng nhập, 0412 token hết hạn (FE gọi refresh rồi thử lại), 0413 token sai,
// 0411 thiếu quyền
@Component
@RequiredArgsConstructor
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    // RFC 6750: thiếu token chỉ báo scheme, token sai/hết hạn thêm error. Scheme Bearer không làm
    // trình duyệt bật hộp thoại đăng nhập như Basic
    private static final String BEARER = "Bearer";
    private static final String INVALID_TOKEN = "Bearer error=\"invalid_token\"";

    private final ProblemDetailFactory problemFactory;
    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        ErrorCode errorCode = getErrorCode(ex);
        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                errorCode == ErrorCode.UNAUTHORIZED ? BEARER : INVALID_TOKEN);
        write(response, problemFactory.create(errorCode, request));
    }

    @Override
    public void handle(
            HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        write(response, problemFactory.create(ErrorCode.FORBIDDEN, request));
    }

    private ErrorCode getErrorCode(AuthenticationException ex) {
        if (!(ex instanceof InvalidBearerTokenException)) {
            return ErrorCode.UNAUTHORIZED;
        }
        if (ex.getCause() instanceof JwtValidationException jwtEx) {
            boolean expired =
                    jwtEx.getErrors().stream()
                            .anyMatch(e ->
                                    e.getDescription() != null
                                            && e.getDescription().contains("expired"));
            if (expired) {
                return ErrorCode.TOKEN_EXPIRED;
            }
        }
        return ErrorCode.TOKEN_INVALID;
    }

    private void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
