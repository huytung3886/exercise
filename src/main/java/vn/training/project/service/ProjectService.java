package vn.training.project.service;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import vn.training.common.base.BaseCrudService;
import vn.training.common.base.SoftDeleteEntity;
import vn.training.common.base.SortWhitelist;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.BusinessException;
import vn.training.common.util.SpecUtils;
import vn.training.project.dto.MemberRequest;
import vn.training.project.dto.ProjectFilter;
import vn.training.project.dto.ProjectRequest;
import vn.training.project.dto.ProjectResponse;
import vn.training.project.entity.Project;
import vn.training.project.entity.ProjectMember;
import vn.training.project.enums.MemberRole;
import vn.training.project.mapper.ProjectMapper;
import vn.training.project.repository.ProjectRepository;
import vn.training.user.entity.User;
import vn.training.user.repository.UserRepository;

@Service
public class ProjectService
        extends BaseCrudService<Project, ProjectFilter, ProjectRequest, ProjectResponse> {

    private static final SortWhitelist SORT_WHITELIST =
            SortWhitelist.of("code", "name", "status", "startDate", "endDate", "createdDate")
                    .defaultSort(Sort.by("code"));

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMapper projectMapper;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ProjectMapper projectMapper) {
        super(projectRepository, "project");
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.projectMapper = projectMapper;
    }

    @Override
    protected Specification<Project> buildFilter(ProjectFilter filter) {
        Specification<Project> spec =
                SpecUtils.<Project>like(filter.getKeyword(), "code", "name")
                        .and(SpecUtils.equal("status", filter.getStatus()));
        if (filter.getMemberUserId() != null) {
            spec = spec.and(hasMember(filter.getMemberUserId()));
        }
        return spec;
    }

    @Override
    protected SortWhitelist sortWhitelist() {
        return SORT_WHITELIST;
    }

    @Override
    protected Project findActive(Long id) {
        return projectRepository
                .findDetailById(id)
                .orElseThrow(() -> BusinessException.notFound("project", id));
    }

    @Override
    protected void validate(ProjectRequest request, Project current) {
        String code = request.getCode().toUpperCase(Locale.ROOT);
        if (current == null
                && projectRepository.existsByCodeAndDeleted(code, SoftDeleteEntity.NOT_DELETED)) {
            throw new BusinessException(ErrorCode.DATA_DUPLICATED, "project.codeTaken", code)
                    .field("code");
        }
        if (current != null && !current.getCode().equals(code)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE, "field.immutable", "code")
                    .field("code");
        }
        if (request.getEndDate() != null && request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE, "project.dateRange")
                    .field("endDate");
        }
        validateMembers(request.getMembers());
    }

    @Override
    protected Project newEntity(ProjectRequest request) {
        return new Project(request.getCode().toUpperCase(Locale.ROOT));
    }

    @Override
    protected void copyToEntity(ProjectRequest request, Project project) {
        projectMapper.copyToEntity(request, project);

        Map<Long, MemberRole> roleByUserId = new LinkedHashMap<>();
        request.getMembers().forEach(m -> roleByUserId.put(m.getUserId(), m.getRole()));
        Map<Long, User> users = findActiveUsers(roleByUserId.keySet().stream().toList());
        project.syncMembers(roleByUserId, users::get);
    }

    @Override
    protected ProjectResponse toResponse(Project project) {
        return projectMapper.toResponse(project);
    }

    private void validateMembers(List<MemberRequest> members) {
        Map<Long, Integer> indexByUserId = new LinkedHashMap<>();
        for (int i = 0; i < members.size(); i++) {
            Long userId = members.get(i).getUserId();
            if (indexByUserId.putIfAbsent(userId, i) != null) {
                throw new BusinessException(
                                ErrorCode.BUSINESS_RULE, "project.memberDuplicated", userId)
                        .field("members[" + i + "].userId");
            }
        }
        if (members.stream().noneMatch(m -> m.getRole() == MemberRole.OWNER)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE, "project.ownerRequired")
                    .field("members");
        }
        Map<Long, User> users = findActiveUsers(List.copyOf(indexByUserId.keySet()));
        indexByUserId.forEach((userId, index) -> {
            if (!users.containsKey(userId)) {
                throw new BusinessException(
                                ErrorCode.BUSINESS_RULE, "project.memberNotFound", userId)
                        .field("members[" + index + "].userId");
            }
        });
    }

    private Map<Long, User> findActiveUsers(List<Long> ids) {
        return userRepository.findByIdInAndDeleted(ids, SoftDeleteEntity.NOT_DELETED).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    // dùng EXISTS thay cho JOIN để 1 project không bị lặp dòng khi lọc theo member
    private static Specification<Project> hasMember(Long userId) {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<ProjectMember> member = subquery.from(ProjectMember.class);
            subquery.select(member.get("id"))
                    .where(
                            cb.equal(member.get("project"), root),
                            cb.equal(member.get("user").get("id"), userId));
            return cb.exists(subquery);
        };
    }
}
