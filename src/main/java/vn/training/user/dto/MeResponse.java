package vn.training.user.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.enums.Role;

// GET /api/v1/me, FE dùng để hiện tên, dựng menu và ẩn/hiện nút theo permissions
@Getter
@Setter
public class MeResponse {
    private Long userId;
    private String username;
    private String fullName;
    private List<Role> roles;
    private List<String> permissions;
    private ProfileResponse profile;
}
