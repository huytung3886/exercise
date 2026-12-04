package vn.training.project.dto;

import lombok.Getter;
import lombok.Setter;
import vn.training.project.enums.MemberRole;

@Getter
@Setter
public class MemberResponse {
    private Long userId;
    private String username;
    private String fullName;
    private MemberRole role;
}
