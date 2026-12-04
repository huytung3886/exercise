package vn.training.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import vn.training.common.enums.ErrorCode;
import vn.training.common.filter.RequestIdFilter;

/**
 * Dựng body lỗi theo chuẩn ProblemDetail (RFC 9457), thêm các trường riêng: code, key, message,
 * path, errors, requestId, timestamp.
 */
@Component
@RequiredArgsConstructor
public class ProblemDetailFactory {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;
    private final Clock clock;

    public ProblemDetail create(BusinessException ex, HttpServletRequest request) {
        Locale locale = localeResolver.resolveLocale(request);
        String message = getMessage(ex.getErrorCode(), ex.getMessageKey(), ex.getArgs(), locale);
        List<ErrorItem> errors =
                ex.getField() == null
                        ? List.of()
                        : List.of(
                                new ErrorItem(ex.getField(), ex.getErrorCode().getCode(), message));

        ProblemDetail problem =
                build(
                        ex.getStatus(),
                        ex.getErrorCode(),
                        ex.getMessageKey(),
                        message,
                        errors,
                        request);
        ex.getExtra().forEach(problem::setProperty);
        return problem;
    }

    public ProblemDetail create(ErrorCode errorCode, HttpServletRequest request) {
        return create(errorCode.getStatus(), errorCode, null, List.of(), request);
    }

    public ProblemDetail create(
            HttpStatusCode status,
            ErrorCode errorCode,
            String messageKey,
            List<ErrorItem> errors,
            HttpServletRequest request,
            Object... args) {
        Locale locale = localeResolver.resolveLocale(request);
        String message = getMessage(errorCode, messageKey, args, locale);
        return build(status, errorCode, messageKey, message, errors, request);
    }

    public String getMessage(String key, HttpServletRequest request, Object... args) {
        return messageSource.getMessage(key, args, key, localeResolver.resolveLocale(request));
    }

    private ProblemDetail build(
            HttpStatusCode status,
            ErrorCode errorCode,
            String messageKey,
            String message,
            List<ErrorItem> errors,
            HttpServletRequest request) {
        Locale locale = localeResolver.resolveLocale(request);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setTitle(
                messageSource.getMessage(errorCode.getMessageKey(), null, message, locale));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", errorCode.getCode());
        if (messageKey != null) {
            problem.setProperty("key", messageKey);
        }
        problem.setProperty("message", message);
        problem.setProperty("path", request.getRequestURI());
        if (!errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        problem.setProperty("requestId", RequestIdFilter.getRequestId(request));
        problem.setProperty("timestamp", clock.instant().truncatedTo(ChronoUnit.SECONDS));
        return problem;
    }

    private String getMessage(ErrorCode errorCode, String key, Object[] args, Locale locale) {
        String common =
                messageSource.getMessage(
                        errorCode.getMessageKey(), null, errorCode.getCode(), locale);
        if (key == null) {
            return common;
        }
        return messageSource.getMessage(key, toTextArgs(args), common, locale);
    }

    // MessageFormat in số kiểu 1,234 (en) hoặc 1.234 (vi), id thì phải in nguyên
    private static Object[] toTextArgs(Object[] args) {
        if (args == null) {
            return null;
        }
        Object[] result = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            result[i] = args[i] instanceof Number ? args[i].toString() : args[i];
        }
        return result;
    }
}
