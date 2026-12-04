package vn.training.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.training.auth.dto.AuthTokens;
import vn.training.auth.dto.LoginRequest;
import vn.training.auth.dto.LoginResponse;
import vn.training.auth.service.AuthService;
import vn.training.common.security.AuthCookies;

@Tag(name = "Auth")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookies authCookies;

    @Operation(summary = "Đăng nhập", description = "Token trả về trong cookie HttpOnly")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return withCookies(authService.login(request));
    }

    @Operation(summary = "Cấp lại access token bằng refresh token trong cookie")
    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = AuthCookies.REFRESH_TOKEN, required = false) String refreshToken) {
        return withCookies(authService.refresh(refreshToken));
    }

    @Operation(summary = "Đăng xuất")
    @ApiResponse(responseCode = "204", description = "Đã đăng xuất, xoá cookie token")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookies.REFRESH_TOKEN, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookies.clearAccessToken().toString())
                .header(HttpHeaders.SET_COOKIE, authCookies.clearRefreshToken().toString())
                .build();
    }

    private ResponseEntity<LoginResponse> withCookies(AuthTokens tokens) {
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookies
                                .accessToken(tokens.accessToken(), tokens.accessTokenTtl())
                                .toString())
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookies
                                .refreshToken(tokens.refreshToken(), tokens.refreshTokenTtl())
                                .toString())
                .body(new LoginResponse(tokens.accessTokenTtl().toSeconds()));
    }
}
