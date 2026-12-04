package vn.training.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import vn.training.project.enums.MemberRole;

@Getter
@Setter
public class MemberRequest {

    @NotNull private Long userId;

    @NotNull private MemberRole role;
}
