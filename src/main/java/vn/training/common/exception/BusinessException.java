package vn.training.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import vn.training.common.enums.ErrorCode;

/**
 * Lỗi nghiệp vụ trả về cho client. Câu thông báo lấy theo messageKey trong messages.properties.
 *
 * <pre>
 * throw new BusinessException(ErrorCode.DATA_DUPLICATED, "project.codeTaken", code).field("code");
 * </pre>
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String messageKey;
    private final transient Object[] args;
    private final transient Map<String, Object> extra = new LinkedHashMap<>();
    private HttpStatus status;
    private String field;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    public BusinessException(ErrorCode errorCode, String messageKey, Object... args) {
        super(messageKey != null ? messageKey : errorCode.getMessageKey());
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.args = args;
        this.status = errorCode.getStatus();
    }

    public static BusinessException notFound(String entityName, Object id) {
        return new BusinessException(ErrorCode.DATA_NOT_FOUND, "data.notFound", entityName, id);
    }

    public BusinessException field(String field) {
        this.field = field;
        return this;
    }

    // cùng mã 0491 nhưng sai version trong If-Match thì 412 thay vì 409
    public BusinessException status(HttpStatus status) {
        this.status = status;
        return this;
    }

    public BusinessException put(String key, Object value) {
        extra.put(key, value);
        return this;
    }
}
