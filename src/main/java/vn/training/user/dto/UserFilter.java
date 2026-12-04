package vn.training.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.enums.Role;

@Getter
@Setter
public class UserFilter {

    // tìm trong username, fullName
    @Size(max = 100)
    private String keyword;

    private Role role;
    private Boolean enabled;
}
