package vn.training.project.controller;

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
import vn.training.project.dto.ProjectFilter;
import vn.training.project.dto.ProjectRequest;
import vn.training.project.dto.ProjectResponse;
import vn.training.project.service.ProjectService;

@Tag(name = "Project")
@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @Operation(
            summary = "Tìm kiếm dự án",
            description = "includeDeleted = \"only\" để xem thùng rác")
    @PostMapping("/search")
    @PreAuthorize(
            "hasAuthority('PROJECT:SEARCH') and (!#request.onlyDeleted or hasAuthority('PROJECT:RESTORE'))")
    public PageResponse<ProjectResponse> search(
            @Valid @RequestBody SearchRequest<ProjectFilter> request) {
        return projectService.search(request);
    }

    @Operation(summary = "Xem chi tiết dự án, kèm thành viên")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT:VIEW')")
    public ResponseEntity<ProjectResponse> getById(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        return ResponseUtils.ok(projectService.getById(id), ifNoneMatch);
    }

    @Operation(summary = "Thêm dự án")
    @ApiResponse(responseCode = "201", description = "Đã tạo. Header Location, ETag = \"0\"")
    @PostMapping
    @PreAuthorize("hasAuthority('PROJECT:CREATE')")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        return ResponseUtils.created(projectService.create(request));
    }

    @Operation(
            summary = "Sửa dự án",
            description = "Gửi version qua header If-Match hoặc trường version")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT:UPDATE')")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody ProjectRequest request) {
        return ResponseUtils.ok(projectService.update(id, ifMatch, request));
    }

    @Operation(summary = "Xoá dự án (xoá mềm)", description = "Bắt buộc header If-Match")
    @ApiResponse(responseCode = "204", description = "Đã xoá")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT:DELETE')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        projectService.delete(id, ifMatch);
        return ResponseUtils.noContent();
    }

    @Operation(summary = "Khôi phục dự án đã xoá")
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAuthority('PROJECT:RESTORE')")
    public ResponseEntity<ProjectResponse> restore(@PathVariable Long id) {
        return ResponseUtils.ok(projectService.restore(id));
    }
}
