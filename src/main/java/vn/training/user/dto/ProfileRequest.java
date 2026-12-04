package vn.training.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseRequest;

@Getter
@Setter
public class ProfileRequest extends BaseRequest {

    @Email
    @Size(max = 255)
    private String email;

    @Pattern(regexp = "\\+?[0-9]{8,15}")
    private String phone;

    @Past private LocalDate birthDate;

    @Size(max = 500)
    private String address;
}
