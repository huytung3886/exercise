package vn.training.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.training.common.dto.PageResponse;
import vn.training.common.dto.SearchRequest;
import vn.training.common.util.ResponseUtils;
import vn.training.user.dto.UserFilter;
import vn.training.user.dto.UserRequest;
import vn.training.user.dto.UserResponse;
import vn.training.user.service.UserService;

@Tag(name = "User")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Tìm kiếm người dùng")
    @PostMapping("/search")
    @PreAuthorize(
            "hasAuthority('USER:SEARCH') and (!#request.onlyDeleted or hasAuthority('USER:RESTORE'))")
    public PageResponse<UserResponse> search(
            @Valid @RequestBody SearchRequest<UserFilter> request) {
        return userService.search(request);
    }

    @Operation(summary = "Xem chi tiết người dùng")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER:VIEW')")
    public ResponseEntity<UserResponse> getById(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        return ResponseUtils.ok(userService.getById(id), ifNoneMatch);
    }

    @Operation(summary = "Thêm người dùng")
    @ApiResponse(responseCode = "201", description = "Đã tạo. Header Location, ETag = \"0\"")
    @PostMapping
    @PreAuthorize("hasAuthority('USER:CREATE')")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        return ResponseUtils.created(userService.create(request));
    }

    @Operation(
            summary = "Sửa người dùng",
            description = "Gửi version qua header If-Match hoặc trường version")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER:UPDATE')")
    public ResponseEntity<UserResponse> update(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody UserRequest request) {
        return ResponseUtils.ok(userService.update(id, ifMatch, request));
    }

    @Operation(summary = "Xoá người dùng (xoá mềm)", description = "Bắt buộc header If-Match")
    @ApiResponse(responseCode = "204", description = "Đã xoá")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USER:DELETE')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        userService.delete(id, ifMatch);
        return ResponseUtils.noContent();
    }

    @Operation(summary = "Khôi phục người dùng đã xoá")
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAuthority('USER:RESTORE')")
    public ResponseEntity<UserResponse> restore(@PathVariable Long id) {
        return ResponseUtils.ok(userService.restore(id));
    }
}
