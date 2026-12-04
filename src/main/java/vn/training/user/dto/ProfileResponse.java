package vn.training.user.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseResponse;

@Getter
@Setter
public class ProfileResponse extends BaseResponse {
    private String email;
    private String phone;
    private LocalDate birthDate;
    private String address;
}
