package vn.training.user;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import vn.training.common.enums.Role;
import vn.training.support.IntegrationTest;
import vn.training.user.entity.User;

class UserApiTest extends IntegrationTest {

    private static final String NEW_USER =
            """
            {"username": "binh", "password": "Secret123", "fullName": "Trần Bình",
             "enabled": true, "roles": ["MEMBER"]}
            """;

    @Test
    @DisplayName("GET /me: trả roles, permissions và profile (quan hệ 1-1)")
    void getMe() throws Exception {
        Cookie admin = loginAs("admin", Role.MANAGER);

        mockMvc.perform(get("/api/v1/me").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.roles[0]").value("MANAGER"))
                .andExpect(jsonPath("$.permissions", hasItem("PROJECT:CREATE")))
                .andExpect(jsonPath("$.profile.version").value(0));
    }

    @Test
    @DisplayName(
            "PUT /me/profile: thiếu version 428 mã 0428; If-Match đúng 200 và version tăng lên 1")
    void updateProfile() throws Exception {
        Cookie cookie = loginAs("an", Role.MEMBER);
        String body =
                "{\"email\": \"an@example.com\", \"phone\": \"0912345678\", \"birthDate\": \"1999-05-01\"}";

        mockMvc.perform(
                        put("/api/v1/me/profile")
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.code").value("0428"))
                .andExpect(jsonPath("$.title").value("Thiếu version của dữ liệu"));

        mockMvc.perform(
                        put("/api/v1/me/profile")
                                .cookie(cookie)
                                .header(HttpHeaders.IF_MATCH, "\"0\"")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.email").value("an@example.com"))
                .andExpect(jsonPath("$.birthDate").value("1999-05-01"));

        mockMvc.perform(
                        put("/api/v1/me/profile")
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"khong-phai-email\", \"version\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
    }

    @Test
    @DisplayName("admin tạo user: 201 kèm Location, user mới đăng nhập được và có profile")
    void createUser_success() throws Exception {
        Cookie admin = loginAs("admin", Role.ADMIN);

        mockMvc.perform(
                        post("/api/v1/users")
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(NEW_USER))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/v1/users/")))
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.username").value("binh"))
                .andExpect(jsonPath("$.createdBy").isNotEmpty());

        Cookie binh = accessCookie(loginWithPassword("binh", "Secret123"));
        mockMvc.perform(get("/api/v1/me").cookie(binh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").exists());
    }

    @Test
    @DisplayName("tạo user trùng username: 409 mã 0490; thiếu password: 400")
    void createUser_duplicateAndMissingPassword() throws Exception {
        Cookie admin = loginAs("admin", Role.ADMIN);
        createUser("binh", Role.MEMBER);

        mockMvc.perform(
                        post("/api/v1/users")
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(NEW_USER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("0490"))
                .andExpect(jsonPath("$.errors[0].field").value("username"));

        mockMvc.perform(
                        post("/api/v1/users")
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        NEW_USER.replace("binh", "cuong")
                                                .replace("\"password\": \"Secret123\",", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    @DisplayName(
            "mật khẩu 25 ký tự có dấu (75 byte) qua @Size nhưng quá 72 byte của BCrypt: 400 mã 0402")
    void createUser_passwordOverBcryptLimit() throws Exception {
        Cookie admin = loginAs("admin", Role.ADMIN);

        mockMvc.perform(
                        post("/api/v1/users")
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(NEW_USER.replace("Secret123", "ệ".repeat(25))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0402"))
                .andExpect(jsonPath("$.key").value("user.passwordTooLong"))
                .andExpect(jsonPath("$.errors[0].field").value("password"))
                .andExpect(
                        jsonPath("$.message")
                                .value("Mật khẩu dài tối đa 72 byte (chữ có dấu tính 2-3 byte)"));
    }

    @Test
    @DisplayName("MEMBER tạo user: 403 mã 0411")
    void createUser_forbidden() throws Exception {
        Cookie member = loginAs("an", Role.MEMBER);

        mockMvc.perform(
                        post("/api/v1/users")
                                .cookie(member)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(NEW_USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("0411"));
    }

    @Test
    @DisplayName(
            "sửa user: đổi username 422, đổi tên và role 200; tự xoá mình 422; xoá người khác 204")
    void updateAndDeleteUser() throws Exception {
        Cookie admin = loginAs("admin", Role.ADMIN);
        User binh = createUser("binh", Role.MEMBER);
        User self =
                userRepository.findAll().stream()
                        .filter(u -> u.getUsername().equals("admin"))
                        .findFirst()
                        .orElseThrow();

        mockMvc.perform(
                        put("/api/v1/users/" + binh.getId())
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        NEW_USER.replace("\"binh\"", "\"binh2\"")
                                                .replace("}", ", \"version\": 0}")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].field").value("username"));

        mockMvc.perform(
                        put("/api/v1/users/" + binh.getId())
                                .cookie(admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"username": "binh", "fullName": "Trần Văn Bình", "enabled": true,
                                         "roles": ["MANAGER", "MEMBER"], "version": 0}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Trần Văn Bình"))
                .andExpect(jsonPath("$.roles", hasSize(2)))
                .andExpect(jsonPath("$.version").value(1));

        mockMvc.perform(
                        delete("/api/v1/users/" + self.getId())
                                .cookie(admin)
                                .header(HttpHeaders.IF_MATCH, "\"0\""))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.key").value("user.deleteSelf"));

        mockMvc.perform(
                        delete("/api/v1/users/" + binh.getId())
                                .cookie(admin)
                                .header(HttpHeaders.IF_MATCH, "\"1\""))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/users/" + binh.getId()).cookie(admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/users/" + binh.getId() + "/restore").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("binh"));
    }

    @Test
    @DisplayName("tìm user theo keyword và role")
    void searchUsers() throws Exception {
        Cookie manager = loginAs("quanly", Role.MANAGER);
        createUser("an", Role.MEMBER);
        createUser("binh", Role.MEMBER, Role.MANAGER);

        mockMvc.perform(
                        post("/api/v1/users/search")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"filters\": {\"role\": \"MEMBER\"}, \"sort\": [\"username,desc\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metaData.totalCount").value(2))
                .andExpect(jsonPath("$.data[0].username").value("binh"));

        mockMvc.perform(
                        post("/api/v1/users/search")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"filters\": {\"keyword\": \"qUaN\"}}"))
                .andExpect(jsonPath("$.metaData.totalCount").value(1))
                .andExpect(jsonPath("$.data[0].username").value("quanly"));
    }

    private Cookie[] loginWithPassword(String username, String password) throws Exception {
        return mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\": \""
                                                + username
                                                + "\", \"password\": \""
                                                + password
                                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookies();
    }
}
