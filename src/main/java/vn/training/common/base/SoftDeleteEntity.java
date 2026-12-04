package vn.training.common.base;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;

/**
 * Xoá mềm kiểu viz-core: deleted = 0 là còn sống, xoá thì ghi số lấy từ sequence delete_seq. Unique
 * key viết kèm cột deleted, vd UNIQUE (code, deleted), nên xoá xong tạo lại mã cũ vẫn được.
 */
@Getter
@MappedSuperclass
public abstract class SoftDeleteEntity extends BaseEntity {

    public static final long NOT_DELETED = 0L;

    @Column(name = "deleted", nullable = false)
    private long deleted = NOT_DELETED;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    public boolean isDeleted() {
        return deleted != NOT_DELETED;
    }

    public void markDeleted(long deleteSeq, Instant deletedAt, String deletedBy) {
        this.deleted = deleteSeq;
        this.deletedAt = deletedAt;
        this.deletedBy = deletedBy;
    }

    public void restore() {
        this.deleted = NOT_DELETED;
        this.deletedAt = null;
        this.deletedBy = null;
    }
}
