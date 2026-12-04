package vn.training.project.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import vn.training.common.base.BaseRequest;
import vn.training.project.enums.ProjectStatus;

@Getter
@Setter
public class ProjectRequest extends BaseRequest {

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "[A-Za-z0-9_.-]+")
    private String code;

    @NotBlank
    @Size(max = 255)
    private String name;

    @Size(max = 2000)
    private String description;

    @NotNull private ProjectStatus status;

    @NotNull private LocalDate startDate;

    private LocalDate endDate;

    @NotEmpty
    @Size(max = 100)
    private List<@Valid @NotNull MemberRequest> members;
}
