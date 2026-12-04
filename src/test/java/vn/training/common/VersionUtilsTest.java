package vn.training.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import vn.training.common.exception.BusinessException;
import vn.training.common.util.VersionUtils;
import vn.training.project.entity.Project;

class VersionUtilsTest {

    @Test
    @DisplayName("đọc If-Match: \"3\", W/\"3\", 3 đều ra 3; rỗng ra null; sai dạng thì lỗi 400")
    void parseETag() {
        assertThat(VersionUtils.parseETag("\"3\"")).isEqualTo(3L);
        assertThat(VersionUtils.parseETag("W/\"3\"")).isEqualTo(3L);
        assertThat(VersionUtils.parseETag("3")).isEqualTo(3L);
        assertThat(VersionUtils.parseETag(" ")).isNull();
        assertThatThrownBy(() -> VersionUtils.parseETag("abc"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("If-None-Match có nhiều giá trị, khớp 1 cái là đủ")
    void matchesETag() {
        assertThat(VersionUtils.matchesETag("\"1\", \"2\"", 2)).isTrue();
        assertThat(VersionUtils.matchesETag("\"1\"", 2)).isFalse();
        assertThat(VersionUtils.matchesETag(null, 2)).isFalse();
    }

    @Test
    @DisplayName(
            "sửa: đúng version thì qua; thiếu 428; If-Match cũ 412; body cũ 409; hai nguồn lệch nhau 400")
    void checkForUpdate() {
        Project project = projectWithVersion(2L);

        assertThatCode(() -> VersionUtils.checkForUpdate("\"2\"", null, project))
                .doesNotThrowAnyException();
        assertThatCode(() -> VersionUtils.checkForUpdate(null, 2L, project))
                .doesNotThrowAnyException();
        assertThat(statusOf(() -> VersionUtils.checkForUpdate(null, null, project)))
                .isEqualTo(HttpStatus.PRECONDITION_REQUIRED);
        assertThat(statusOf(() -> VersionUtils.checkForUpdate("\"1\"", null, project)))
                .isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(statusOf(() -> VersionUtils.checkForUpdate(null, 1L, project)))
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(statusOf(() -> VersionUtils.checkForUpdate("\"2\"", 1L, project)))
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("xoá: bắt buộc If-Match")
    void checkForDelete() {
        Project project = projectWithVersion(0L);

        assertThatCode(() -> VersionUtils.checkForDelete("\"0\"", project))
                .doesNotThrowAnyException();
        assertThat(statusOf(() -> VersionUtils.checkForDelete(null, project)))
                .isEqualTo(HttpStatus.PRECONDITION_REQUIRED);
    }

    @Test
    @DisplayName("bản nhận version trực tiếp (không entity) cùng luật, lỗi kèm version hiện tại")
    void checkWithoutEntity() {
        assertThatCode(() -> VersionUtils.checkForUpdate(null, 3L, 3L, "an"))
                .doesNotThrowAnyException();
        assertThat(statusOf(() -> VersionUtils.checkForDelete("\"2\"", 3L, "an")))
                .isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThatThrownBy(() -> VersionUtils.checkForUpdate(null, 2L, 3L, "an"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> {
                            assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                            assertThat(e.getExtra())
                                    .containsEntry("currentVersion", 3L)
                                    .containsEntry("lastModifiedBy", "an");
                        });
    }

    private static Project projectWithVersion(long version) {
        Project project = new Project("CRM");
        ReflectionTestUtils.setField(project, "version", version);
        return project;
    }

    private static HttpStatus statusOf(Runnable action) {
        try {
            action.run();
        } catch (BusinessException e) {
            return e.getStatus();
        }
        throw new AssertionError("Không ném BusinessException");
    }
}
