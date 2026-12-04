package vn.training.common.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.fileupload.impl.FileSizeLimitExceededException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingRequestValueException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import vn.training.common.enums.ErrorCode;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final int MARIADB_DUPLICATE_ENTRY = 1062;

    private final ProblemDetailFactory problemFactory;

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {
        return toResponse(problemFactory.create(ex, request));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(HttpServletRequest request) {
        return toResponse(problemFactory.create(ErrorCode.FORBIDDEN, request));
    }

    // Hai người cùng sửa, Hibernate thấy version trong DB đã đổi lúc ghi
    @ExceptionHandler({
        ObjectOptimisticLockingFailureException.class,
        OptimisticLockException.class
    })
    public ResponseEntity<ProblemDetail> handleOptimisticLock(HttpServletRequest request) {
        return toResponse(
                problemFactory.create(
                        HttpStatus.CONFLICT,
                        ErrorCode.DATA_CONFLICT,
                        "version.concurrent",
                        List.of(),
                        request));
    }

    // @Validated trên class: ràng buộc tham số kiểm qua AOP, lỗi là ConstraintViolationException
    // thay vì HandlerMethodValidationException như kiểm sẵn của Spring MVC
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        List<ErrorItem> errors =
                ex.getConstraintViolations().stream()
                        .map(v ->
                                new ErrorItem(
                                        violationPath(v),
                                        v.getConstraintDescriptor()
                                                .getAnnotation()
                                                .annotationType()
                                                .getSimpleName(),
                                        v.getMessage()))
                        .toList();
        return toResponse(
                problemFactory.create(
                        HttpStatus.BAD_REQUEST,
                        ErrorCode.VALIDATION_FAILED,
                        null,
                        errors,
                        request));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(ex);
        if (cause instanceof SQLException sqlEx
                && sqlEx.getErrorCode() == MARIADB_DUPLICATE_ENTRY) {
            return toResponse(
                    problemFactory.create(
                            HttpStatus.CONFLICT,
                            ErrorCode.DATA_DUPLICATED,
                            "data.duplicated",
                            List.of(),
                            request));
        }
        log.warn("Data integrity violation at {}", request.getRequestURI(), ex);
        return toResponse(
                problemFactory.create(
                        HttpStatus.CONFLICT,
                        ErrorCode.STATE_CONFLICT,
                        "data.integrity",
                        List.of(),
                        request));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error at {}", request.getRequestURI(), ex);
        return toResponse(problemFactory.create(ErrorCode.INTERNAL_ERROR, request));
    }

    // Các lỗi mặc định của Spring MVC đi qua đây, đổi sang mã lỗi của mình
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest webRequest) {
        HttpServletRequest request = ((ServletWebRequest) webRequest).getRequest();
        ProblemDetail problem;
        if (ex instanceof MethodArgumentNotValidException e) {
            problem = validationProblem(e, request);
        } else if (ex instanceof HandlerMethodValidationException e) {
            problem = methodValidationProblem(e, request);
        } else if (ex instanceof HttpMessageNotReadableException e) {
            problem = unreadableProblem(e, request);
        } else if (ex instanceof TypeMismatchException e) {
            problem =
                    fieldProblem(
                            ErrorCode.INVALID_ARGUMENT_TYPE,
                            "argument.type",
                            e.getPropertyName(),
                            request);
        } else if (ex instanceof MissingRequestValueException e) {
            problem =
                    fieldProblem(
                            ErrorCode.MANDATORY_FIELD_MISSING,
                            "argument.missing",
                            missingName(e),
                            request);
        } else if (ex instanceof NoResourceFoundException
                || ex instanceof NoHandlerFoundException) {
            problem = problemFactory.create(ErrorCode.NOT_FOUND, request);
        } else if (ex instanceof HttpRequestMethodNotSupportedException) {
            problem = problemFactory.create(ErrorCode.METHOD_NOT_ALLOWED, request);
        } else if (ex instanceof HttpMediaTypeNotSupportedException) {
            problem = problemFactory.create(ErrorCode.UNSUPPORTED_MEDIA_TYPE, request);
        } else if (ex instanceof HttpMediaTypeNotAcceptableException) {
            problem = problemFactory.create(ErrorCode.NOT_ACCEPTABLE, request);
        } else if (ex instanceof MaxUploadSizeExceededException e) {
            problem = problemFactory.create(uploadErrorCode(e), request);
        } else if (statusCode.is5xxServerError()) {
            log.error("Spring MVC error at {}", request.getRequestURI(), ex);
            problem = problemFactory.create(ErrorCode.INTERNAL_ERROR, request);
        } else {
            problem =
                    problemFactory.create(
                            statusCode, ErrorCode.BAD_REQUEST, null, List.of(), request);
        }
        return new ResponseEntity<>(problem, headers, problem.getStatus());
    }

    private ProblemDetail validationProblem(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ErrorItem> errors = new ArrayList<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(e ->
                        errors.add(
                                new ErrorItem(e.getField(), e.getCode(), e.getDefaultMessage())));
        ex.getBindingResult()
                .getGlobalErrors()
                .forEach(e -> errors.add(new ErrorItem(null, e.getCode(), e.getDefaultMessage())));
        return problemFactory.create(
                HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, null, errors, request);
    }

    // Ràng buộc đặt thẳng trên tham số (@RequestParam @Min(1) int page), Spring MVC tự kiểm.
    // @Valid @RequestBody cũng vào đây (ParameterErrors) khi hàm có thêm tham số bị ràng buộc
    private ProblemDetail methodValidationProblem(
            HandlerMethodValidationException ex, HttpServletRequest request) {
        List<ErrorItem> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String parameter = parameterName(result.getMethodParameter());
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                String field = error instanceof FieldError e ? e.getField() : parameter;
                String code =
                        error instanceof DefaultMessageSourceResolvable r ? r.getCode() : null;
                errors.add(new ErrorItem(field, code, error.getDefaultMessage()));
            }
        }
        return problemFactory.create(
                HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, null, errors, request);
    }

    private ProblemDetail unreadableProblem(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        if (ex.getCause() instanceof UnrecognizedPropertyException e) {
            return fieldProblem(ErrorCode.BAD_REQUEST, "field.unknown", jsonPath(e), request);
        }
        if (ex.getCause() instanceof MismatchedInputException e) {
            return fieldProblem(
                    ErrorCode.INVALID_ARGUMENT_TYPE, "argument.type", jsonPath(e), request);
        }
        return problemFactory.create(ErrorCode.JSON_INVALID, request);
    }

    private ProblemDetail fieldProblem(
            ErrorCode errorCode, String key, String field, HttpServletRequest request) {
        String message = problemFactory.getMessage(key, request, field);
        return problemFactory.create(
                errorCode.getStatus(),
                errorCode,
                key,
                List.of(new ErrorItem(field, errorCode.getCode(), message)),
                request,
                field);
    }

    private static String missingName(MissingRequestValueException ex) {
        if (ex instanceof MissingServletRequestParameterException e) {
            return e.getParameterName();
        }
        if (ex instanceof MissingRequestHeaderException e) {
            return e.getHeaderName();
        }
        if (ex instanceof MissingRequestCookieException e) {
            return e.getCookieName();
        }
        return "?";
    }

    // tên client gửi lên: @RequestParam("size") int pageSize thì là size
    private static String parameterName(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        return parameter.getParameterName();
    }

    // kiểm tham số hàm thì propertyPath là "list.page" (tên hàm.tên tham số), bỏ tên hàm
    private static String violationPath(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        return violation.getExecutableParameters() != null
                ? path.substring(path.indexOf('.') + 1)
                : path;
    }

    // Tomcat báo 1 file vượt spring.servlet.multipart.max-file-size bằng
    // FileSizeLimitExceededException, cả request vượt max-request-size bằng
    // SizeLimitExceededException
    private static ErrorCode uploadErrorCode(MaxUploadSizeExceededException ex) {
        return NestedExceptionUtils.getMostSpecificCause(ex)
                        instanceof FileSizeLimitExceededException
                ? ErrorCode.FILE_TOO_LARGE
                : ErrorCode.PAYLOAD_TOO_LARGE;
    }

    // members[0].role
    private static String jsonPath(JsonMappingException ex) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference ref : ex.getPath()) {
            if (ref.getFieldName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(ref.getFieldName());
            } else if (ref.getIndex() >= 0) {
                path.append('[').append(ref.getIndex()).append(']');
            }
        }
        return path.toString();
    }

    private static ResponseEntity<ProblemDetail> toResponse(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }
}
