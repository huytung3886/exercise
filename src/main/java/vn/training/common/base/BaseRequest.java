package vn.training.common.base;

import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class BaseRequest {

    // version client đang giữ, dùng khi sửa. Có thể gửi qua header If-Match thay cho trường này
    @PositiveOrZero private Long version;
}
