package vn.training.user.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.training.common.base.AuditableEntity;

/**
 * Quan hệ 1-1 với User, dùng chung khoá chính: user_profile.user_id vừa là PK vừa là FK tới
 * app_user.id (@MapsId). Mỗi user có đúng một profile, tạo cùng lúc với user.
 */
@Getter
@Setter
@Entity
@Table(name = "user_profile")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends AuditableEntity {

    @Id
    @Column(name = "user_id")
    private Long id;

    @JsonIgnore
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    @Setter(AccessLevel.NONE)
    private User user;

    @Column(name = "email")
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "address", length = 500)
    private String address;

    public UserProfile(User user) {
        this.user = user;
    }
}
