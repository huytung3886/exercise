package vn.training.common.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.domain.Page;

// {"data": [...], "metaData": {"page", "pageSize", "totalCount", "pageCount", "hasNext"}}
@Getter
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> data;
    private MetaData metaData;

    public static <T> PageResponse<T> of(Page<?> page, List<T> data) {
        MetaData metaData =
                new MetaData(
                        page.getNumber() + 1,
                        page.getSize(),
                        page.getTotalElements(),
                        page.getTotalPages(),
                        page.hasNext());
        return new PageResponse<>(data, metaData);
    }

    public record MetaData(
            int page, int pageSize, long totalCount, int pageCount, boolean hasNext) {}
}
