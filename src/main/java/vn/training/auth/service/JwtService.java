package vn.training.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import vn.training.common.config.AppProperties;
import vn.training.common.security.SecurityConfig;
import vn.training.user.entity.User;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final AppProperties appProperties;
    private final Clock clock;

    public String generateAccessToken(User user) {
        AppProperties.Jwt jwt = appProperties.getSecurity().getJwt();
        Instant now = clock.instant();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .issuer(jwt.getIssuer())
                        .subject(String.valueOf(user.getId()))
                        .issuedAt(now)
                        .expiresAt(now.plus(jwt.getAccessTokenTtl()))
                        .claim(SecurityConfig.USERNAME_CLAIM, user.getUsername())
                        .claim(
                                SecurityConfig.ROLES_CLAIM,
                                user.getRoles().stream().map(Enum::name).sorted().toList())
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Duration getAccessTokenTtl() {
        return appProperties.getSecurity().getJwt().getAccessTokenTtl();
    }
}
