package vn.training.project.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.training.common.base.SoftDeleteEntity;
import vn.training.project.enums.MemberRole;
import vn.training.project.enums.ProjectStatus;
import vn.training.user.entity.User;

@Getter
@Setter
@Entity
@Table(name = "project")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Project extends SoftDeleteEntity {

    @Setter(AccessLevel.NONE)
    @Column(name = "code", nullable = false, updatable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    // MariaDB: Hibernate mặc định map enum sang kiểu ENUM của DB, ép về VARCHAR cho khớp migration
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private ProjectStatus status;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    // 1 project - n member. mappedBy: khoá ngoại project_id nằm ở bảng project_member.
    // cascade ALL + orphanRemoval: lưu project là lưu luôn member, bỏ khỏi list là xoá dòng đó
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @Setter(AccessLevel.NONE)
    @JsonIgnore
    private List<ProjectMember> members = new ArrayList<>();

    public Project(String code) {
        this.code = code;
    }

    /**
     * Đồng bộ danh sách thành viên theo request: ai không còn thì xoá, ai đổi vai trò thì sửa, ai
     * mới thì thêm. Không xoá hết rồi thêm lại vì Hibernate chạy INSERT trước DELETE, sẽ đụng
     * unique (project_id, user_id).
     */
    public void syncMembers(Map<Long, MemberRole> roleByUserId, Function<Long, User> findUser) {
        members.removeIf(member -> !roleByUserId.containsKey(member.getUser().getId()));

        Set<Long> existingUserIds = new HashSet<>();
        for (ProjectMember member : members) {
            member.setRole(roleByUserId.get(member.getUser().getId()));
            existingUserIds.add(member.getUser().getId());
        }

        roleByUserId.forEach((userId, role) -> {
            if (!existingUserIds.contains(userId)) {
                members.add(new ProjectMember(this, findUser.apply(userId), role));
            }
        });
    }
}
