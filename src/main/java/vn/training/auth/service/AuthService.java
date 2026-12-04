package vn.training.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.training.auth.dto.AuthTokens;
import vn.training.auth.dto.LoginRequest;
import vn.training.auth.entity.RefreshToken;
import vn.training.auth.repository.RefreshTokenRepository;
import vn.training.common.base.SoftDeleteEntity;
import vn.training.common.config.AppProperties;
import vn.training.common.enums.ErrorCode;
import vn.training.common.exception.BusinessException;
import vn.training.user.entity.User;
import vn.training.user.repository.UserRepository;

@Slf4j
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    // username không tồn tại vẫn so với hash giả, để thời gian trả lời như nhau, khó dò username
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties,
            Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.clock = clock;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthTokens login(LoginRequest request) {
        User user =
                userRepository
                        .findByUsernameAndDeleted(
                                request.getUsername(), SoftDeleteEntity.NOT_DELETED)
                        .orElse(null);
        String passwordHash = user != null ? user.getPasswordHash() : dummyPasswordHash;
        boolean passwordMatched = passwordEncoder.matches(request.getPassword(), passwordHash);

        if (user == null || !passwordMatched || !user.isEnabled()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "auth.badCredentials");
        }
        return issueTokens(user);
    }

    // Mỗi refresh token chỉ dùng được 1 lần. Token đã thu hồi mà vẫn bị dùng lại nghĩa là có thể
    // đã bị lộ, thu hồi hết token của user đó bắt đăng nhập lại.
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthTokens refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidRefreshToken();
        }
        RefreshToken token =
                refreshTokenRepository
                        .findByTokenHash(sha256(rawToken))
                        .orElseThrow(this::invalidRefreshToken);
        Instant now = clock.instant();
        User user = token.getUser();

        if (token.isRevoked()) {
            log.warn("Refresh token reused, revoke all tokens of user {}", user.getId());
            refreshTokenRepository.revokeAllByUserId(user.getId(), now);
            throw invalidRefreshToken();
        }
        if (token.isExpired(now) || user.isDeleted() || !user.isEnabled()) {
            throw invalidRefreshToken();
        }
        token.revoke(now);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository
                .findByTokenHash(sha256(rawToken))
                .ifPresent(token -> token.revoke(clock.instant()));
    }

    private AuthTokens issueTokens(User user) {
        Duration refreshTtl = appProperties.getSecurity().getJwt().getRefreshTokenTtl();
        String refreshToken = randomToken();
        refreshTokenRepository.save(
                new RefreshToken(user, sha256(refreshToken), clock.instant().plus(refreshTtl)));

        String accessToken = jwtService.generateAccessToken(user);
        return new AuthTokens(
                accessToken, jwtService.getAccessTokenTtl(), refreshToken, refreshTtl);
    }

    private BusinessException invalidRefreshToken() {
        return new BusinessException(ErrorCode.TOKEN_INVALID, "auth.refreshInvalid");
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // JDK nào cũng có SHA-256
            throw new IllegalStateException(e);
        }
    }
}
