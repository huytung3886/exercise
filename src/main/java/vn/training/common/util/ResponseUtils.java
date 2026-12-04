package vn.training.common.util;

import java.net.URI;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import vn.training.common.base.BaseResponse;

// Response của các API CRUD luôn kèm ETag = version để client gửi lại khi sửa/xoá
public final class ResponseUtils {

    private ResponseUtils() {}

    public static <T extends BaseResponse> ResponseEntity<T> ok(T body) {
        return ResponseEntity.ok().eTag(VersionUtils.toETag(body.getVersion())).body(body);
    }

    // trả 304 nếu client đang giữ đúng version này (header If-None-Match)
    public static <T extends BaseResponse> ResponseEntity<T> ok(T body, String ifNoneMatch) {
        if (VersionUtils.matchesETag(ifNoneMatch, body.getVersion())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .eTag(VersionUtils.toETag(body.getVersion()))
                    .build();
        }
        return ResponseEntity.ok()
                .eTag(VersionUtils.toETag(body.getVersion()))
                .cacheControl(CacheControl.noCache().cachePrivate())
                .body(body);
    }

    public static <T extends BaseResponse> ResponseEntity<T> created(T body) {
        URI location =
                ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(body.getId())
                        .toUri();
        return ResponseEntity.created(location)
                .eTag(VersionUtils.toETag(body.getVersion()))
                .body(body);
    }

    public static ResponseEntity<Void> noContent() {
        return ResponseEntity.noContent().build();
    }
}
