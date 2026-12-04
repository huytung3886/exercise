package vn.training.common.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import java.io.IOException;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    // cắt khoảng trắng 2 đầu mọi chuỗi gửi lên, tránh lưu " ABC " khác "ABC"
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer trimStringCustomizer() {
        return builder -> builder.deserializerByType(String.class, new TrimStringDeserializer());
    }

    static class TrimStringDeserializer extends StdScalarDeserializer<String> {

        TrimStringDeserializer() {
            super(String.class);
        }

        @Override
        public String deserialize(JsonParser parser, DeserializationContext context)
                throws IOException {
            String value = StringDeserializer.instance.deserialize(parser, context);
            return value != null ? value.trim() : null;
        }
    }
}
