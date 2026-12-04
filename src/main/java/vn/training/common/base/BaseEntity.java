package vn.training.common.base;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

// id lấy từ sequence <tên bảng>_seq (TableSequenceNamingStrategy), sequence tạo INCREMENT BY 50
// cho khớp allocationSize mặc định của Hibernate
@Getter
@MappedSuperclass
public abstract class BaseEntity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;
}
