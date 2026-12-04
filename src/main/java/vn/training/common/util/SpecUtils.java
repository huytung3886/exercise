package vn.training.common.util;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import vn.training.common.base.SoftDeleteEntity;

// Điều kiện lọc dùng chung. Giá trị null/rỗng thì bỏ qua điều kiện đó.
public final class SpecUtils {

    public static final char LIKE_ESCAPE = '!';

    private SpecUtils() {}

    public static <E extends SoftDeleteEntity> Specification<E> notDeleted() {
        return (root, query, cb) -> cb.equal(root.get("deleted"), SoftDeleteEntity.NOT_DELETED);
    }

    public static <E extends SoftDeleteEntity> Specification<E> deleted() {
        return (root, query, cb) -> cb.notEqual(root.get("deleted"), SoftDeleteEntity.NOT_DELETED);
    }

    public static <E> Specification<E> idEquals(Long id) {
        return (root, query, cb) -> cb.equal(root.get("id"), id);
    }

    // field có thể đi qua quan hệ, vd "project.id"
    public static <E> Specification<E> equal(String field, Object value) {
        return (root, query, cb) ->
                value == null ? cb.conjunction() : cb.equal(path(root, field), value);
    }

    public static <E> Specification<E> like(String keyword, String... fields) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) {
                return cb.conjunction();
            }
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            List<Predicate> predicates = new ArrayList<>();
            for (String field : fields) {
                predicates.add(cb.like(path(root, field).as(String.class), pattern, LIKE_ESCAPE));
            }
            return cb.or(predicates.toArray(new Predicate[0]));
        };
    }

    private static Path<?> path(Root<?> root, String field) {
        Path<?> path = root;
        for (String part : field.split("\\.")) {
            path = path.get(part);
        }
        return path;
    }

    // người dùng gõ % hoặc _ thì tìm đúng ký tự đó chứ không phải ký tự đại diện
    public static String escapeLike(String value) {
        StringBuilder sb = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c == LIKE_ESCAPE || c == '%' || c == '_') {
                sb.append(LIKE_ESCAPE);
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
