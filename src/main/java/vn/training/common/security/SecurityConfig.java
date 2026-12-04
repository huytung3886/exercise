package vn.training.common.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import vn.training.common.config.AppProperties;
import vn.training.common.enums.Role;
import vn.training.common.filter.RequestIdFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    public static final String ROLES_CLAIM = "roles";
    public static final String USERNAME_CLAIM = "preferred_username";

    private static final String[] PUBLIC_URLS = {
        "/auth/login",
        "/auth/refresh-token",
        "/auth/logout",
        "/actuator/health/**",
        "/actuator/info",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/swagger-ui.html",
        "/error"
    };

    private final SecurityErrorHandler securityErrorHandler;
    private final AppProperties appProperties;
    private final RolePermissions rolePermissions;

    // Tắt CSRF: API stateless, cookie có SameSite nên site khác không gửi kèm cookie được
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder)
            throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers(PUBLIC_URLS).permitAll().anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 ->
                        oauth2.bearerTokenResolver(new CookieBearerTokenResolver())
                                .jwt(jwt ->
                                        jwt.decoder(jwtDecoder)
                                                .jwtAuthenticationConverter(
                                                        jwtAuthenticationConverter()))
                                .authenticationEntryPoint(securityErrorHandler)
                                .accessDeniedHandler(securityErrorHandler))
                .exceptionHandling(ex ->
                        ex.authenticationEntryPoint(securityErrorHandler)
                                .accessDeniedHandler(securityErrorHandler));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // FE chạy qua proxy của Angular (cùng origin) thì không cần CORS
    private CorsConfigurationSource corsConfigurationSource() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        List<String> origins =
                appProperties.getSecurity().getCorsAllowedOrigins().stream()
                        .filter(origin -> !origin.isBlank())
                        .toList();
        if (origins.isEmpty()) {
            return source;
        }
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(
                List.of(
                        HttpHeaders.CONTENT_TYPE,
                        HttpHeaders.ACCEPT_LANGUAGE,
                        HttpHeaders.IF_MATCH,
                        HttpHeaders.IF_NONE_MATCH,
                        RequestIdFilter.HEADER));
        config.setExposedHeaders(
                List.of(HttpHeaders.ETAG, HttpHeaders.LOCATION, RequestIdFilter.HEADER));
        config.setAllowCredentials(true);
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    // claim roles: ["MANAGER"] -> ROLE_MANAGER + các quyền của role (PROJECT:CREATE, ...)
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::getAuthorities);
        return converter;
    }

    private Collection<GrantedAuthority> getAuthorities(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        List<String> claim = jwt.getClaimAsStringList(ROLES_CLAIM);
        if (claim == null) {
            return authorities;
        }
        List<Role> roles = new ArrayList<>();
        for (Role role : Role.values()) {
            if (claim.contains(role.name())) {
                roles.add(role);
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
            }
        }
        rolePermissions.of(roles).forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));
        return authorities;
    }
}
