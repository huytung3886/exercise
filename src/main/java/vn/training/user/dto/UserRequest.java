package vn.training.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseRequest;
import vn.training.common.enums.Role;

@Getter
@Setter
public class UserRequest extends BaseRequest {

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "[a-z0-9._-]+")
    private String username;

    // bắt buộc khi tạo, khi sửa để trống là giữ mật khẩu cũ. @Size đếm ký tự, giới hạn 72 byte
    // của BCrypt kiểm ở UserService.validate
    @Size(min = 8, max = 72)
    private String password;

    @NotBlank
    @Size(max = 255)
    private String fullName;

    @NotNull private Boolean enabled;

    @NotEmpty private Set<Role> roles;
}
