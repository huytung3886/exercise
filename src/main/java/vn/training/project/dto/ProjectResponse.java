package vn.training.project.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseResponse;
import vn.training.project.enums.ProjectStatus;

@Getter
@Setter
public class ProjectResponse extends BaseResponse {
    private String code;
    private String name;
    private String description;
    private ProjectStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<MemberResponse> members;
}
