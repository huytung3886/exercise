package vn.training.auth.dto;

import java.time.Duration;

public record AuthTokens(
        String accessToken,
        Duration accessTokenTtl,
        String refreshToken,
        Duration refreshTokenTtl) {}
