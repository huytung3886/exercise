package vn.training.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.DispatcherServletAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.MultipartAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.ServletWebServerFactoryAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import vn.training.common.exception.GlobalExceptionHandler;
import vn.training.common.exception.ProblemDetailFactory;

// Upload vượt spring.servlet.multipart.*: Tomcat chặn trước khi tới controller, base trả 413 dạng
// ProblemDetail. Chạy Tomcat thật (cổng ngẫu nhiên) vì MockMvc không kiểm giới hạn này
@SpringBootTest(
        webEnvironment = WebEnvironment.RANDOM_PORT,
        classes = {
            GlobalExceptionHandler.class,
            ProblemDetailFactory.class,
            UploadLimitTest.ClockConfig.class,
            UploadLimitTest.UploadController.class
        },
        properties = {
            "spring.servlet.multipart.max-file-size=1KB",
            "spring.servlet.multipart.max-request-size=4KB"
        })
@ImportAutoConfiguration({
    ServletWebServerFactoryAutoConfiguration.class,
    DispatcherServletAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    MultipartAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    JacksonAutoConfiguration.class,
    MessageSourceAutoConfiguration.class
})
class UploadLimitTest {

    @LocalServerPort private int port;

    @RestController
    static class UploadController {
        @PostMapping("/demo/upload")
        public Map<String, Integer> upload(@RequestParam("files") MultipartFile[] files) {
            return Map.of("count", files.length);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }

    /*
     * max-file-size 1KB, max-request-size 4KB:
     *
     *   1 file 2000 byte -> {"type":"about:blank","title":"File vượt quá dung lượng cho phép",
     *                        "status":413,...,"instance":"/demo/upload","code":"0407",...}
     *   5 file 1000 byte -> {"type":"about:blank","title":"Dữ liệu gửi lên quá lớn","status":413,
     *                        ...,"code":"0405","message":"Dữ liệu gửi lên quá lớn",...}
     */
    @Test
    @DisplayName(
            "upload: 1 file quá max-file-size 413 mã 0407; cả request quá max-request-size 413 mã 0405")
    void uploadTooLarge() {
        assertThat(upload(1, 500).get("count").asInt()).isEqualTo(1);

        JsonNode fileTooLarge = upload(1, 2000);
        assertThat(fileTooLarge.get("status").asInt()).isEqualTo(413);
        assertThat(fileTooLarge.get("code").asText()).isEqualTo("0407");
        assertThat(fileTooLarge.get("title").asText())
                .isEqualTo("File vượt quá dung lượng cho phép");

        JsonNode requestTooLarge = upload(5, 1000);
        assertThat(requestTooLarge.get("status").asInt()).isEqualTo(413);
        assertThat(requestTooLarge.get("code").asText()).isEqualTo("0405");
    }

    private JsonNode upload(int fileCount, int fileSize) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        for (int i = 0; i < fileCount; i++) {
            String filename = "file" + i + ".bin";
            // part là file khi resource có tên file
            parts.add(
                    "files",
                    new ByteArrayResource(new byte[fileSize]) {
                        @Override
                        public String getFilename() {
                            return filename;
                        }
                    });
        }
        return RestClient.create("http://localhost:" + port)
                .post()
                .uri("/demo/upload")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts)
                .retrieve()
                // đọc cả body lỗi, không ném exception khi 4xx
                .onStatus(status -> true, (request, response) -> {})
                .body(JsonNode.class);
    }
}
