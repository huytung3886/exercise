package vn.training.common.util;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import vn.training.common.base.AuditableEntity;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.BusinessException;

/**
 * Kiểm version trước khi ghi (khoá lạc quan), cùng luật với viz-core:
 *
 * <ul>
 *   <li>không gửi version: 428 mã 0428
 *   <li>If-Match cũ: 412 mã 0491
 *   <li>version trong body cũ: 409 mã 0491
 *   <li>If-Match khác version trong body: 400
 * </ul>
 */
public final class VersionUtils {

    private static final Pattern ETAG = Pattern.compile("^(?:W/)?\"?(\\d{1,18})\"?$");

    private VersionUtils() {}

    public static String toETag(long version) {
        return "\"" + version + "\"";
    }

    public static Long parseETag(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        Matcher matcher = ETAG.matcher(header.trim());
        if (!matcher.matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "version.invalid").field("If-Match");
        }
        return Long.valueOf(matcher.group(1));
    }

    public static boolean matchesETag(String ifNoneMatch, long version) {
        if (ifNoneMatch == null) {
            return false;
        }
        for (String value : ifNoneMatch.split(",")) {
            Matcher matcher = ETAG.matcher(value.trim());
            if (matcher.matches() && Long.parseLong(matcher.group(1)) == version) {
                return true;
            }
        }
        return false;
    }

    public static void checkForUpdate(String ifMatch, Long bodyVersion, AuditableEntity entity) {
        checkForUpdate(ifMatch, bodyVersion, entity.getVersion(), entity.getLastModifiedBy());
    }

    // bản không cần entity JPA, cho đối tượng domain tự giữ version (vd hexagonal ở giai đoạn 4)
    public static void checkForUpdate(
            String ifMatch, Long bodyVersion, Long currentVersion, String lastModifiedBy) {
        Long headerVersion = parseETag(ifMatch);
        if (headerVersion != null && bodyVersion != null && !headerVersion.equals(bodyVersion)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "version.ambiguous");
        }
        if (headerVersion != null) {
            checkSameVersion(
                    headerVersion, currentVersion, lastModifiedBy, HttpStatus.PRECONDITION_FAILED);
        } else if (bodyVersion != null) {
            checkSameVersion(bodyVersion, currentVersion, lastModifiedBy, HttpStatus.CONFLICT);
        } else {
            throw versionRequired();
        }
    }

    public static void checkForDelete(String ifMatch, AuditableEntity entity) {
        checkForDelete(ifMatch, entity.getVersion(), entity.getLastModifiedBy());
    }

    // DELETE không có body nên version bắt buộc đi qua If-Match
    public static void checkForDelete(String ifMatch, Long currentVersion, String lastModifiedBy) {
        Long headerVersion = parseETag(ifMatch);
        if (headerVersion == null) {
            throw versionRequired();
        }
        checkSameVersion(
                headerVersion, currentVersion, lastModifiedBy, HttpStatus.PRECONDITION_FAILED);
    }

    private static void checkSameVersion(
            long expected, Long currentVersion, String lastModifiedBy, HttpStatus status) {
        if (!Objects.equals(currentVersion, expected)) {
            throw new BusinessException(ErrorCode.DATA_CONFLICT, "version.stale", expected)
                    .status(status)
                    .put("currentVersion", currentVersion)
                    .put("lastModifiedBy", lastModifiedBy);
        }
    }

    private static BusinessException versionRequired() {
        return new BusinessException(ErrorCode.VERSION_REQUIRED, "version.required");
    }
}
