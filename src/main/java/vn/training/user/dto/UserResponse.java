package vn.training.user.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseResponse;
import vn.training.common.enums.Role;

@Getter
@Setter
public class UserResponse extends BaseResponse {
    private String username;
    private String fullName;
    private boolean enabled;
    private List<Role> roles;
}
