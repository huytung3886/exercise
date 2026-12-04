package vn.training.common.security;

import java.util.Map;
import java.util.Set;
import vn.training.common.enums.Role;

/**
 * Mỗi module khai quyền của mình: mã quyền dạng {@code <TÀI NGUYÊN>:<THAO TÁC>} và role nào có
 * quyền nào. Viết 1 class @Component implements interface này trong module, không sửa Role hay file
 * chung. ADMIN không cần khai, tự có mọi quyền trong permissions().
 *
 * <pre>
 * &#64;Component
 * public class TaskPermissions implements ModulePermissions {
 *     public static final String SEARCH = "TASK:SEARCH";
 *     ...
 *     public Set&lt;String&gt; permissions() { return Set.of(SEARCH, VIEW, ...); }
 *     public Map&lt;Role, Set&lt;String&gt;&gt; permissionsByRole() {
 *         return Map.of(Role.MANAGER, Set.of(SEARCH, ...), Role.MEMBER, Set.of(SEARCH));
 *     }
 * }
 * </pre>
 */
public interface ModulePermissions {

    // mọi quyền của module, kể cả quyền chỉ ADMIN có
    Set<String> permissions();

    Map<Role, Set<String>> permissionsByRole();
}
