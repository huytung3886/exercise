package vn.training.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import vn.training.common.enums.Role;
import vn.training.common.security.AuthCookies;
import vn.training.support.IntegrationTest;

class AuthApiTest extends IntegrationTest {

    @Test
    @DisplayName("login đúng: 200, cookie access token HttpOnly, refresh token chỉ gửi tới /auth")
    void login_success() throws Exception {
        createUser("an", Role.MEMBER);

        MvcResult result =
                mockMvc.perform(
                                post("/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                "{\"username\": \"an\", \"password\": \""
                                                        + PASSWORD
                                                        + "\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.expiresIn").value(900))
                        .andReturn();

        Cookie access = accessCookie(result.getResponse().getCookies());
        Cookie refresh = refreshCookie(result.getResponse().getCookies());
        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.getPath()).isEqualTo("/");
        assertThat(refresh.isHttpOnly()).isTrue();
        assertThat(refresh.getPath()).isEqualTo("/auth");
    }

    @Test
    @DisplayName("login sai mật khẩu hoặc user không tồn tại: 401 mã 0410")
    void login_wrongPassword() throws Exception {
        createUser("an", Role.MEMBER);

        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\": \"an\", \"password\": \"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0410"))
                .andExpect(jsonPath("$.key").value("auth.badCredentials"));

        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\": \"nobody\", \"password\": \"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0410"));
    }

    @Test
    @DisplayName("login thiếu password: 400 mã 0402, errors chỉ ra trường password")
    void login_validation() throws Exception {
        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\": \"an\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0402"))
                .andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    @DisplayName(
            "gọi API không có token: 401 mã 0410, WWW-Authenticate: Bearer; token sai: 401 mã 0413,"
                    + " kèm error=\"invalid_token\"")
    void callApi_withoutOrWithInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.code").value("0410"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());

        mockMvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized())
                .andExpect(
                        header().string(
                                        HttpHeaders.WWW_AUTHENTICATE,
                                        "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.code").value("0413"));

        mockMvc.perform(
                        get("/api/v1/me")
                                .cookie(new Cookie(AuthCookies.ACCESS_TOKEN, "abc.def.ghi")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0413"));
    }

    @Test
    @DisplayName(
            "refresh: cấp token mới; dùng lại refresh token cũ thì 401 và mọi token của user bị thu hồi")
    void refresh_rotatesAndDetectsReuse() throws Exception {
        createUser("an", Role.MEMBER);
        Cookie oldRefresh = refreshCookie(login("an"));

        MvcResult refreshed =
                mockMvc.perform(post("/auth/refresh-token").cookie(oldRefresh))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.expiresIn").value(900))
                        .andReturn();
        Cookie newRefresh = refreshCookie(refreshed.getResponse().getCookies());
        Cookie newAccess = accessCookie(refreshed.getResponse().getCookies());
        assertThat(newRefresh.getValue()).isNotEqualTo(oldRefresh.getValue());
        mockMvc.perform(get("/api/v1/me").cookie(newAccess)).andExpect(status().isOk());

        mockMvc.perform(post("/auth/refresh-token").cookie(oldRefresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0413"));

        mockMvc.perform(post("/auth/refresh-token").cookie(newRefresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0413"));
    }

    @Test
    @DisplayName("refresh không có cookie: 401 mã 0413")
    void refresh_withoutCookie() throws Exception {
        mockMvc.perform(post("/auth/refresh-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("0413"));
    }

    @Test
    @DisplayName("logout: 204, xoá cookie, refresh token không dùng được nữa")
    void logout() throws Exception {
        createUser("an", Role.MEMBER);
        Cookie refresh = refreshCookie(login("an"));

        MvcResult result =
                mockMvc.perform(post("/auth/logout").cookie(refresh))
                        .andExpect(status().isNoContent())
                        .andReturn();
        assertThat(accessCookie(result.getResponse().getCookies()).getMaxAge()).isZero();

        mockMvc.perform(post("/auth/refresh-token").cookie(refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("user bị khoá (enabled = false) không đăng nhập được")
    void login_disabledUser() throws Exception {
        var user = createUser("an", Role.MEMBER);
        user.setEnabled(false);
        userRepository.save(user);

        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\": \"an\", \"password\": \""
                                                + PASSWORD
                                                + "\"}"))
                .andExpect(status().isUnauthorized());
    }
}
