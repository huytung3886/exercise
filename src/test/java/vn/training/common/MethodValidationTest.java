package vn.training.common;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.training.common.exception.GlobalExceptionHandler;
import vn.training.common.exception.ProblemDetailFactory;

// Ràng buộc trên tham số (không phải body) cũng ra 400 mã 0402 kèm errors[], cùng dạng lỗi @Valid.
// Base chưa có API nào như vậy nên dựng controller riêng, không DB, không đăng nhập
@WebMvcTest(excludeAutoConfiguration = SecurityAutoConfiguration.class)
@ContextConfiguration(
        classes = {
            GlobalExceptionHandler.class,
            ProblemDetailFactory.class,
            MethodValidationTest.ClockConfig.class,
            MethodValidationTest.ItemController.class,
            MethodValidationTest.LegacyController.class
        })
class MethodValidationTest {

    @Autowired private MockMvc mockMvc;

    record EventRequest(
            @FutureOrPresent LocalDate date,
            @DecimalMin(value = "0", inclusive = false) BigDecimal price) {}

    @RestController
    static class ItemController {
        // Spring MVC 6.1+ tự kiểm ràng buộc trên tham số, không cần @Validated
        @GetMapping("/demo/items")
        public List<String> list(
                @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int pageSize) {
            return List.of();
        }

        @PostMapping("/demo/events")
        public EventRequest create(@Valid @RequestBody EventRequest request) {
            return request;
        }
    }

    // cách cũ: @Validated trên class, kiểm qua AOP
    @Validated
    @RestController
    static class LegacyController {
        @GetMapping("/demo/legacy")
        public List<String> list(@RequestParam(defaultValue = "1") @Min(1) int page) {
            return List.of();
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }

    @Test
    @DisplayName("@RequestParam @Min: 400 mã 0402, errors[] theo tên tham số client gửi (size)")
    void requestParamConstraint() throws Exception {
        mockMvc.perform(get("/demo/items").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0402"))
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].code").value("Min"))
                .andExpect(jsonPath("$.errors[0].message").value("phải lớn hơn hoặc bằng 1"));
    }

    @Test
    @DisplayName(
            "@Validated trên class (ConstraintViolationException): 400 mã 0402, không thành 500")
    void validatedController() throws Exception {
        mockMvc.perform(get("/demo/legacy").param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0402"))
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].code").value("Min"));
    }

    @Test
    @DisplayName(
            "câu lỗi FutureOrPresent, DecimalMin (inclusive = false) có tiếng Việt và tiếng Anh")
    void constraintMessages() throws Exception {
        String body = "{\"date\": \"2020-01-01\", \"price\": 0}";

        mockMvc.perform(post("/demo/events").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.errors[*].message")
                                .value(
                                        containsInAnyOrder(
                                                "phải là hôm nay hoặc ngày trong tương lai",
                                                "phải lớn hơn 0")));

        mockMvc.perform(
                        post("/demo/events")
                                .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(
                        jsonPath("$.errors[*].message")
                                .value(
                                        containsInAnyOrder(
                                                "must be today or a future date",
                                                "must be greater than 0")));
    }
}
