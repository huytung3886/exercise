package vn.training.common.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Security security = new Security();
    private BootstrapAdmin bootstrapAdmin = new BootstrapAdmin();

    @Getter
    @Setter
    public static class Security {
        private Jwt jwt = new Jwt();
        private boolean cookieSecure = true;
        private List<String> corsAllowedOrigins = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer = "training-api";
        private Duration accessTokenTtl = Duration.ofMinutes(15);
        private Duration refreshTokenTtl = Duration.ofDays(7);
    }

    // tài khoản admin tạo lúc khởi động nếu DB chưa có
    @Getter
    @Setter
    public static class BootstrapAdmin {
        private String username = "admin";
        private String password;
    }
}
