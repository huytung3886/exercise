package vn.training.common.base;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.BusinessException;

/**
 * Chỉ cho sắp xếp theo các trường khai báo, tránh client sort theo cột không có index.
 *
 * <pre>
 * SortWhitelist.of("code", "name", "startDate").defaultSort(Sort.by("code"));
 * </pre>
 */
public class SortWhitelist {

    private final Map<String, String> fields = new HashMap<>();
    private Sort defaultSort = Sort.by("id");

    private SortWhitelist() {
        fields.put("id", "id");
    }

    public static SortWhitelist of(String... fieldNames) {
        SortWhitelist whitelist = new SortWhitelist();
        for (String name : fieldNames) {
            whitelist.fields.put(name, name);
        }
        return whitelist;
    }

    // tên trên API khác tên thuộc tính entity, vd ownerName -> owner.fullName
    public SortWhitelist map(String apiField, String entityPath) {
        fields.put(apiField, entityPath);
        return this;
    }

    public SortWhitelist defaultSort(Sort sort) {
        this.defaultSort = sort;
        return this;
    }

    // ["name,desc", "code"] -> Sort; luôn thêm id cuối để thứ tự giữa các trang không bị nhảy
    public Sort toSort(List<String> sort) {
        Sort result = defaultSort;
        if (sort != null && !sort.isEmpty()) {
            List<Sort.Order> orders = new ArrayList<>();
            for (String item : sort) {
                orders.add(toOrder(item));
            }
            result = Sort.by(orders);
        }
        return result.getOrderFor("id") == null ? result.and(Sort.by("id")) : result;
    }

    private Sort.Order toOrder(String item) {
        String[] parts = item.split(",");
        String field = parts[0].trim();
        String property = fields.get(field);
        if (property == null) {
            throw new BusinessException(ErrorCode.INVALID_SORT_FIELD, "sort.unknown", field)
                    .field("sort");
        }
        if (parts.length == 1 || "asc".equalsIgnoreCase(parts[1].trim())) {
            return Sort.Order.asc(property);
        }
        if ("desc".equalsIgnoreCase(parts[1].trim())) {
            return Sort.Order.desc(property);
        }
        throw new BusinessException(ErrorCode.INVALID_SORT_FIELD, "sort.direction", item)
                .field("sort");
    }
}
