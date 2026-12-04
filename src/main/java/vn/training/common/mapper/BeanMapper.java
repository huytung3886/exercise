package vn.training.common.mapper;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.stereotype.Component;

/**
 * Copy dữ liệu giữa entity và DTO bằng Jackson ObjectMapper, theo tên thuộc tính.
 *
 * <ul>
 *   <li>map(entity, XxxResponse.class): entity -> response
 *   <li>copy(request, entity): đổ request vào entity có sẵn
 * </ul>
 *
 * Lưu ý khi dùng:
 *
 * <ul>
 *   <li>Chỉ ghi qua setter: thuộc tính không có setter (id, version, code...) không bị request ghi
 *       đè.
 *   <li>Quan hệ JPA (@ManyToOne, @OneToMany...) phải gắn @JsonIgnore, mapper tự gán các trường lấy
 *       từ quan hệ. Không thì Jackson đi vòng project -> members -> project, hoặc đụng proxy LAZY
 *       của Hibernate.
 * </ul>
 */
@Component
public class BeanMapper {

    // ObjectMapper riêng, không dùng chung bean của Spring vì cấu hình khác: API thì báo lỗi khi
    // gặp trường lạ, còn copy thì bỏ qua trường không có ở đích
    private final ObjectMapper objectMapper =
            JsonMapper.builder()
                    .findAndAddModules()
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                    .disable(MapperFeature.INFER_PROPERTY_MUTATORS)
                    .disable(MapperFeature.USE_GETTERS_AS_SETTERS)
                    .build();

    public <T> T map(Object source, Class<T> targetType) {
        return objectMapper.convertValue(source, targetType);
    }

    public void copy(Object source, Object target) {
        try {
            objectMapper.updateValue(target, source);
        } catch (JsonMappingException e) {
            throw new IllegalArgumentException(
                    "Không copy được "
                            + source.getClass().getSimpleName()
                            + " sang "
                            + target.getClass().getSimpleName(),
                    e);
        }
    }
}
