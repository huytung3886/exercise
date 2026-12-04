package vn.training.common.enums;

// Quyền của từng role do mỗi module tự khai (ModulePermissions), gộp ở RolePermissions.
// JWT chỉ chứa tên role, quyền suy ra ở server nên sửa bảng quyền không cần cấp lại token.
public enum Role {
    // toàn quyền: mọi quyền mà các module khai báo
    ADMIN,
    MANAGER,
    MEMBER
}
