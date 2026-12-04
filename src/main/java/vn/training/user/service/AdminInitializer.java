package vn.training.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.training.common.config.AppProperties;

// Lần chạy đầu DB chưa có ai, tạo admin từ APP_ADMIN_USERNAME / APP_ADMIN_PASSWORD
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final AppProperties appProperties;
    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.BootstrapAdmin admin = appProperties.getBootstrapAdmin();
        if (!StringUtils.hasText(admin.getPassword())) {
            log.info("APP_ADMIN_PASSWORD is empty, skip creating admin account");
            return;
        }
        userService.createAdminIfMissing(admin.getUsername(), admin.getPassword());
    }
}
