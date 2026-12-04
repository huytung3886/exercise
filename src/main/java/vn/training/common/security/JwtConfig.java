package vn.training.common.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.training.common.config.AppProperties;

// JWT ký HS256 bằng APP_JWT_SECRET. Khi tách auth ra service riêng thì đổi sang RS256 + JWKS
@Configuration
public class JwtConfig {

    private static final int MIN_SECRET_LENGTH = 32;

    @Bean
    public SecretKey jwtSecretKey(AppProperties appProperties) {
        String secret = appProperties.getSecurity().getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "APP_JWT_SECRET (app.security.jwt.secret) phải dài ít nhất "
                            + MIN_SECRET_LENGTH
                            + " ký tự");
        }
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, AppProperties appProperties, Clock clock) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(Duration.ofSeconds(60));
        timestampValidator.setClock(clock);
        JwtIssuerValidator issuerValidator =
                new JwtIssuerValidator(appProperties.getSecurity().getJwt().getIssuer());
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(timestampValidator, issuerValidator));
        return decoder;
    }
}
