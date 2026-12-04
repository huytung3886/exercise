package vn.training.common.base;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

// Không gọi delete...() của JpaRepository, xoá đi qua BaseCrudService.delete() để xoá mềm
@NoRepositoryBean
public interface BaseRepository<E extends SoftDeleteEntity>
        extends JpaRepository<E, Long>, JpaSpecificationExecutor<E> {}
