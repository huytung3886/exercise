package vn.training.common.base;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import vn.training.common.dto.PageResponse;
import vn.training.common.dto.SearchRequest;
import vn.training.common.exception.BusinessException;
import vn.training.common.security.SecurityUtils;
import vn.training.common.util.SpecUtils;
import vn.training.common.util.VersionUtils;

/**
 * CRUD dùng chung: search, get, create, update, delete (xoá mềm), restore.
 *
 * <p>Lớp con chỉ viết phần riêng của module: buildFilter, sortWhitelist, newEntity, copyToEntity,
 * toResponse. Muốn kiểm nghiệp vụ thì override validate, beforeDelete. Người dùng chỉ được thấy một
 * phần dữ liệu (MEMBER chỉ thấy task dự án mình) thì override scope.
 *
 * @param <E> entity
 * @param <F> filter của API search
 * @param <Q> request tạo/sửa
 * @param <R> response
 */
public abstract class BaseCrudService<
        E extends SoftDeleteEntity, F, Q extends BaseRequest, R extends BaseResponse> {

    protected final BaseRepository<E> repository;
    private final String entityName;

    @PersistenceContext protected EntityManager entityManager;

    @Autowired protected Clock clock;

    protected BaseCrudService(BaseRepository<E> repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    // chỉ được gọi khi client có gửi filters, điều kiện bắt buộc thì để ở scope()
    protected abstract Specification<E> buildFilter(F filters);

    // Phạm vi dữ liệu của người đang gọi, luôn áp cho search (kể cả không gửi filters), xem, sửa,
    // xoá, khôi phục. Ngoài phạm vi thì 404 như không tồn tại, không lộ id nào có thật (IDOR).
    // Lớp con override findActive (vd nạp kèm quan hệ) thì tự áp scope()
    protected Specification<E> scope() {
        return Specification.unrestricted();
    }

    protected abstract SortWhitelist sortWhitelist();

    // chỉ gán các trường không được sửa sau khi tạo (mã, username...)
    protected abstract E newEntity(Q request);

    // các trường sửa được, dùng cho cả tạo và sửa
    protected abstract void copyToEntity(Q request, E entity);

    protected abstract R toResponse(E entity);

    // current = null khi tạo mới
    protected void validate(Q request, E current) {}

    protected void beforeDelete(E entity) {}

    protected void afterCreate(E entity) {}

    protected E findActive(Long id) {
        return repository
                .findOne(SpecUtils.<E>notDeleted().and(SpecUtils.idEquals(id)).and(scope()))
                .orElseThrow(() -> BusinessException.notFound(entityName, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<R> search(SearchRequest<F> request) {
        Specification<E> spec =
                request.isOnlyDeleted() ? SpecUtils.deleted() : SpecUtils.notDeleted();
        spec = spec.and(scope());
        if (request.getFilters() != null) {
            spec = spec.and(buildFilter(request.getFilters()));
        }

        int page = request.getPage() != null ? request.getPage() : 1;
        int pageSize = request.getPageSize() != null ? request.getPageSize() : 10;
        PageRequest pageable =
                PageRequest.of(page - 1, pageSize, sortWhitelist().toSort(request.getSort()));

        Page<E> result = repository.findAll(spec, pageable);
        List<R> data = result.getContent().stream().map(this::toResponse).toList();
        return PageResponse.of(result, data);
    }

    @Transactional(readOnly = true)
    public R getById(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional
    public R create(Q request) {
        validate(request, null);
        E entity = newEntity(request);
        copyToEntity(request, entity);
        repository.saveAndFlush(entity);
        afterCreate(entity);
        return toResponse(entity);
    }

    @Transactional
    public R update(Long id, String ifMatch, Q request) {
        E entity = findActive(id);
        VersionUtils.checkForUpdate(ifMatch, request.getVersion(), entity);
        validate(request, entity);

        Long oldVersion = entity.getVersion();
        copyToEntity(request, entity);
        repository.flush();
        if (Objects.equals(oldVersion, entity.getVersion())) {
            // bảng cha không đổi cột nào (vd chỉ đổi bảng con) thì Hibernate không tăng version,
            // tăng tay để ETag cũ của người khác hết hiệu lực
            entityManager.lock(entity, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        }
        return toResponse(entity);
    }

    @Transactional
    public void delete(Long id, String ifMatch) {
        E entity = findActive(id);
        VersionUtils.checkForDelete(ifMatch, entity);
        beforeDelete(entity);
        entity.markDeleted(nextDeleteSeq(), now(), SecurityUtils.getAuditor());
        repository.flush();
    }

    // trùng unique key với bản ghi đang sống thì DB báo lỗi, trả 409 mã 0490
    @Transactional
    public R restore(Long id) {
        E entity =
                repository
                        .findOne(SpecUtils.<E>deleted().and(SpecUtils.idEquals(id)).and(scope()))
                        .orElseThrow(() -> BusinessException.notFound(entityName, id));
        entity.restore();
        repository.flush();
        return toResponse(entity);
    }

    protected Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    private long nextDeleteSeq() {
        Number value =
                (Number)
                        entityManager
                                .createNativeQuery("SELECT NEXT VALUE FOR delete_seq")
                                .getSingleResult();
        return value.longValue();
    }
}
