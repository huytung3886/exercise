package vn.training.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.sql.Statement;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import vn.training.common.enums.Role;
import vn.training.common.security.AuthCookies;
import vn.training.support.lesson.Gd2TestConfig;
import vn.training.support.lesson.Gd3TestConfig;
import vn.training.support.lesson.Gd4TestConfig;
import vn.training.support.lesson.Gd5TestConfig;
import vn.training.user.entity.User;
import vn.training.user.entity.UserProfile;
import vn.training.user.repository.UserProfileRepository;
import vn.training.user.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({
    TestcontainersConfig.class,
    Gd2TestConfig.class,
    Gd3TestConfig.class,
    Gd4TestConfig.class,
    Gd5TestConfig.class
})
public abstract class IntegrationTest {

    protected static final String PASSWORD = "Passw0rd!";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected JdbcTemplate jdbcTemplate;
    @Autowired protected UserRepository userRepository;
    @Autowired protected UserProfileRepository userProfileRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected TransactionTemplate transactionTemplate;
    @Autowired private ObjectProvider<TestCleaner> cleaners;

    // Xoá dữ liệu mọi bảng (trừ lịch sử Flyway) sau mỗi test, bảng mới thêm cũng tự được dọn.
    // Tắt kiểm khoá ngoại trên cùng 1 connection để không phải xoá theo thứ tự bảng con trước.
    // Dữ liệu ngoài DB (Redis, MinIO...) do các bean TestCleaner của từng giai đoạn dọn.
    @AfterEach
    void cleanDatabase() {
        List<String> tables =
                jdbcTemplate.queryForList(
                        "SELECT table_name FROM information_schema.tables"
                                + " WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'"
                                + " AND table_name <> 'flyway_schema_history'",
                        String.class);
        jdbcTemplate.execute(
                (ConnectionCallback<Void>)
                        connection -> {
                            try (Statement statement = connection.createStatement()) {
                                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                                for (String table : tables) {
                                    statement.execute("DELETE FROM " + table);
                                }
                                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
                            }
                            return null;
                        });
        cleaners.orderedStream().forEach(TestCleaner::clean);
    }

    // user và profile phải lưu trong cùng 1 transaction: @MapsId cần User còn được quản lý
    protected User createUser(String username, Role... roles) {
        return transactionTemplate.execute(status -> {
            User user = new User(username);
            user.setFullName("Nguyễn Văn " + username);
            user.setPasswordHash(passwordEncoder.encode(PASSWORD));
            user.setRoles(Set.of(roles));
            userRepository.save(user);
            userProfileRepository.save(new UserProfile(user));
            return user;
        });
    }

    protected Cookie[] login(String username) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"username": "%s", "password": "%s"}
                                                """
                                                        .formatted(username, PASSWORD)))
                        .andExpect(status().isOk())
                        .andReturn();
        return result.getResponse().getCookies();
    }

    protected Cookie accessCookie(Cookie[] cookies) {
        return findCookie(cookies, AuthCookies.ACCESS_TOKEN);
    }

    protected Cookie refreshCookie(Cookie[] cookies) {
        return findCookie(cookies, AuthCookies.REFRESH_TOKEN);
    }

    protected Cookie loginAs(String username, Role... roles) throws Exception {
        createUser(username, roles);
        return accessCookie(login(username));
    }

    protected JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private static Cookie findCookie(Cookie[] cookies, String name) {
        for (Cookie cookie : cookies) {
            if (cookie.getName().equals(name)) {
                return cookie;
            }
        }
        throw new AssertionError("Không có cookie " + name);
    }
}
