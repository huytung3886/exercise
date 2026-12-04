package vn.training.common.security;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Component;
import vn.training.common.enums.Role;

// Gộp quyền mà các module khai (ModulePermissions) thành bảng role -> quyền
@Component
public class RolePermissions {

    private final Map<Role, Set<String>> permissionsByRole = new EnumMap<>(Role.class);

    public RolePermissions(List<ModulePermissions> modules) {
        for (Role role : Role.values()) {
            permissionsByRole.put(role, new HashSet<>());
        }
        for (ModulePermissions module : modules) {
            module.permissionsByRole()
                    .forEach(
                            (role, permissions) -> permissionsByRole.get(role).addAll(permissions));
            permissionsByRole.get(Role.ADMIN).addAll(module.permissions());
        }
    }

    // quyền của user có nhiều role, sắp xếp cho dễ đọc khi trả ra /me
    public Set<String> of(Collection<Role> roles) {
        Set<String> result = new TreeSet<>();
        for (Role role : roles) {
            result.addAll(permissionsByRole.get(role));
        }
        return result;
    }
}
