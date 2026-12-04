package vn.training.user.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;
import vn.training.common.base.BaseRepository;
import vn.training.user.entity.User;

@Repository
public interface UserRepository extends BaseRepository<User> {

    /*
     * Đăng nhập và /me đều cần roles: @EntityGraph nạp luôn trong 1 câu JOIN.
     *
     *   select u1_0.id,...,r1_0.user_id,r1_0.role,u1_0.username,u1_0.version from app_user u1_0
     *       left join user_role r1_0 on u1_0.id=r1_0.user_id
     *       where u1_0.username=? and u1_0.deleted=?
     *
     * Không có @EntityGraph thì gọi getRoles() chạy thêm 1 câu lấy user_role.
     * Ví dụ có đếm số câu SQL: giai đoạn 2, test vidu/m23/FetchDemoTest.
     */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findByUsernameAndDeleted(String username, long deleted);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByIdAndDeleted(Long id, long deleted);

    boolean existsByUsernameAndDeleted(String username, long deleted);

    List<User> findByIdInAndDeleted(Collection<Long> ids, long deleted);
}
