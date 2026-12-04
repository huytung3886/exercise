package vn.training.project.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.training.common.base.BaseRepository;
import vn.training.project.entity.Project;

@Repository
public interface ProjectRepository extends BaseRepository<Project> {

    /*
     * Xem chi tiết cần cả member và user của member. JOIN FETCH lấy hết trong 1 câu:
     *
     *   select p1_0.id,...,m1_0.project_id,m1_0.id,...,u1_0.id,...,u1_0.full_name,...
     *   from project p1_0
     *       left join project_member m1_0 on p1_0.id=m1_0.project_id
     *       left join app_user u1_0 on u1_0.id=m1_0.user_id
     *   where p1_0.id=? and p1_0.deleted=0 order by m1_0.id
     *
     * Không có thì đọc members thêm 1 câu, rồi mỗi member thêm 1 câu lấy user (N+1).
     * Hibernate 6 tự gộp các dòng project trùng khi fetch collection, không cần "distinct".
     * Không dùng JOIN FETCH collection cho danh sách có phân trang: Hibernate bỏ LIMIT, cắt trang
     * trong bộ nhớ. Ví dụ chạy được: giai đoạn 2, test vidu/m23/FetchDemoTest.
     */
    @Query(
            """
            select p from Project p
            left join fetch p.members m
            left join fetch m.user
            where p.id = :id and p.deleted = 0
            """)
    Optional<Project> findDetailById(@Param("id") Long id);

    boolean existsByCodeAndDeleted(String code, long deleted);
}
