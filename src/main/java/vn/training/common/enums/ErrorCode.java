package vn.training.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// Cùng bộ mã với viz-core. Riêng 0428: viz-core dùng 0491 kèm status 428 nên title thành "Dữ liệu
// đã bị người khác sửa" dù chưa ai sửa gì; base tách mã riêng, số theo status như 0429
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    BAD_REQUEST("0400", HttpStatus.BAD_REQUEST),
    MANDATORY_FIELD_MISSING("0401", HttpStatus.BAD_REQUEST),
    VALIDATION_FAILED("0402", HttpStatus.BAD_REQUEST),
    INVALID_ARGUMENT_TYPE("0403", HttpStatus.BAD_REQUEST),
    INVALID_SORT_FIELD("0404", HttpStatus.BAD_REQUEST),
    PAYLOAD_TOO_LARGE("0405", HttpStatus.PAYLOAD_TOO_LARGE),
    NOT_ACCEPTABLE("0406", HttpStatus.NOT_ACCEPTABLE),
    FILE_TOO_LARGE("0407", HttpStatus.PAYLOAD_TOO_LARGE),
    UNAUTHORIZED("0410", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("0411", HttpStatus.FORBIDDEN),
    TOKEN_EXPIRED("0412", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID("0413", HttpStatus.UNAUTHORIZED),
    UNSUPPORTED_MEDIA_TYPE("0415", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    BUSINESS_RULE("0422", HttpStatus.UNPROCESSABLE_ENTITY),
    VERSION_REQUIRED("0428", HttpStatus.PRECONDITION_REQUIRED),
    TOO_MANY_REQUESTS("0429", HttpStatus.TOO_MANY_REQUESTS),
    JSON_INVALID("0430", HttpStatus.BAD_REQUEST),
    NOT_FOUND("0440", HttpStatus.NOT_FOUND),
    DATA_NOT_FOUND("0441", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED("0445", HttpStatus.METHOD_NOT_ALLOWED),
    DATA_DUPLICATED("0490", HttpStatus.CONFLICT),
    DATA_CONFLICT("0491", HttpStatus.CONFLICT),
    STATE_CONFLICT("0492", HttpStatus.CONFLICT),
    INTERNAL_ERROR("0500", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final HttpStatus status;

    public String getMessageKey() {
        return "error." + code;
    }
}
