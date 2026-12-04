package vn.training.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import vn.training.common.base.SortWhitelist;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.BusinessException;

class SortWhitelistTest {

    private final SortWhitelist whitelist =
            SortWhitelist.of("code", "name")
                    .map("ownerName", "owner.fullName")
                    .defaultSort(Sort.by("code"));

    @Test
    @DisplayName("không gửi sort: dùng sort mặc định, thêm id cuối")
    void defaultSort() {
        assertThat(whitelist.toSort(null)).isEqualTo(Sort.by("code").and(Sort.by("id")));
        assertThat(whitelist.toSort(List.of())).isEqualTo(Sort.by("code").and(Sort.by("id")));
    }

    @Test
    @DisplayName("\"name,desc\" và \"ownerName\" đổi đúng sang thuộc tính entity")
    void parse() {
        Sort sort = whitelist.toSort(List.of("name,desc", "ownerName"));

        assertThat(sort.getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sort.getOrderFor("owner.fullName").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(sort.getOrderFor("id")).isNotNull();
    }

    @Test
    @DisplayName("đã sort theo id thì không thêm id lần nữa")
    void sortById() {
        assertThat(whitelist.toSort(List.of("id,desc"))).isEqualTo(Sort.by(Sort.Order.desc("id")));
    }

    @Test
    @DisplayName("trường lạ hoặc chiều sort sai: lỗi mã 0404")
    void invalidSort() {
        assertThatThrownBy(() -> whitelist.toSort(List.of("password")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_SORT_FIELD);
        assertThatThrownBy(() -> whitelist.toSort(List.of("name,up")))
                .isInstanceOf(BusinessException.class)
                .extracting("messageKey")
                .isEqualTo("sort.direction");
    }
}
