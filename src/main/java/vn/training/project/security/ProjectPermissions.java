package vn.training.project.security;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import vn.training.common.enums.Role;
import vn.training.common.security.ModulePermissions;

@Component
public class ProjectPermissions implements ModulePermissions {

    public static final String SEARCH = "PROJECT:SEARCH";
    public static final String VIEW = "PROJECT:VIEW";
    public static final String CREATE = "PROJECT:CREATE";
    public static final String UPDATE = "PROJECT:UPDATE";
    public static final String DELETE = "PROJECT:DELETE";
    public static final String RESTORE = "PROJECT:RESTORE";

    @Override
    public Set<String> permissions() {
        return Set.of(SEARCH, VIEW, CREATE, UPDATE, DELETE, RESTORE);
    }

    @Override
    public Map<Role, Set<String>> permissionsByRole() {
        return Map.of(
                Role.MANAGER, Set.of(SEARCH, VIEW, CREATE, UPDATE, DELETE, RESTORE),
                Role.MEMBER, Set.of(SEARCH, VIEW));
    }
}
