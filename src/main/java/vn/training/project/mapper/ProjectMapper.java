package vn.training.project.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.training.common.mapper.BeanMapper;
import vn.training.project.dto.MemberResponse;
import vn.training.project.dto.ProjectRequest;
import vn.training.project.dto.ProjectResponse;
import vn.training.project.entity.Project;
import vn.training.project.entity.ProjectMember;

@Component
@RequiredArgsConstructor
public class ProjectMapper {

    private final BeanMapper beanMapper;

    public ProjectResponse toResponse(Project project) {
        ProjectResponse response = beanMapper.map(project, ProjectResponse.class);
        response.setMembers(project.getMembers().stream().map(this::toResponse).toList());
        return response;
    }

    // name, description, status, startDate, endDate. code và members service tự xử lý
    public void copyToEntity(ProjectRequest request, Project project) {
        beanMapper.copy(request, project);
    }

    private MemberResponse toResponse(ProjectMember member) {
        MemberResponse response = new MemberResponse();
        response.setUserId(member.getUser().getId());
        response.setUsername(member.getUser().getUsername());
        response.setFullName(member.getUser().getFullName());
        response.setRole(member.getRole());
        return response;
    }
}
