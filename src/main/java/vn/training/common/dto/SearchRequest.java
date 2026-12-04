package vn.training.common.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Body của POST {base}/search, cùng dạng với viz-core:
 *
 * <pre>
 * {"filters": {"keyword": "crm"}, "sort": ["startDate,desc"], "page": 1, "pageSize": 10}
 * </pre>
 *
 * includeDeleted = "only" để xem thùng rác.
 */
@Getter
@Setter
public class SearchRequest<F> {

    public static final int MAX_PAGE_SIZE = 100;

    @Valid private F filters;

    @Size(max = 5)
    private List<String> sort;

    @Min(1)
    private Integer page = 1;

    @Min(1)
    @Max(MAX_PAGE_SIZE)
    private Integer pageSize = 10;

    @Pattern(regexp = "only|false")
    private String includeDeleted;

    public boolean isOnlyDeleted() {
        return "only".equals(includeDeleted);
    }
}
