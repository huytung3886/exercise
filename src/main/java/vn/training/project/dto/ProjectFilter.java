package vn.training.project.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import vn.training.project.enums.ProjectStatus;

@Getter
@Setter
public class ProjectFilter {

    // tìm trong code, name
    @Size(max = 100)
    private String keyword;

    private ProjectStatus status;

    // dự án có user này tham gia
    private Long memberUserId;
}
