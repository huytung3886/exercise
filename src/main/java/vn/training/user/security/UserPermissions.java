package vn.training.user.security;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import vn.training.common.enums.Role;
import vn.training.common.security.ModulePermissions;

@Component
public class UserPermissions implements ModulePermissions {

    public static final String SEARCH = "USER:SEARCH";
    public static final String VIEW = "USER:VIEW";
    public static final String CREATE = "USER:CREATE";
    public static final String UPDATE = "USER:UPDATE";
    public static final String DELETE = "USER:DELETE";
    public static final String RESTORE = "USER:RESTORE";

    @Override
    public Set<String> permissions() {
        return Set.of(SEARCH, VIEW, CREATE, UPDATE, DELETE, RESTORE);
    }

    // tạo, sửa, xoá user chỉ ADMIN; MANAGER, MEMBER xem được để chọn thành viên dự án
    @Override
    public Map<Role, Set<String>> permissionsByRole() {
        return Map.of(
                Role.MANAGER, Set.of(SEARCH, VIEW),
                Role.MEMBER, Set.of(SEARCH, VIEW));
    }
}
