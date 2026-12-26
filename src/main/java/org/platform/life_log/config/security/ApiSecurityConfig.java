package org.platform.life_log.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.filter.JwtFilter;
import org.platform.life_log.payload.errors.ErrorDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.JwtService;
import org.platform.life_log.utils.Msg;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.security.config.Customizer.withDefaults;

/**
 * /api/** uchun alohida zanjiri: stateless, Bearer JWT. Telegram webhook zanjiri (SecurityConfig) o'zgarmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@Configuration
@RequiredArgsConstructor
public class ApiSecurityConfig {

    private static final String[] PUBLIC_POST = {
            "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/telegram", "/api/v1/auth/google", "/api/v1/auth/telegram-webapp",
            "/api/v1/auth/telegram-code", "/api/v1/auth/telegram-code/verify", "/api/v1/auth/telegram-code/login",
            "/api/v1/auth/verify-email", "/api/v1/auth/verify-email/link", "/api/v1/auth/verify-email/resend",
            "/api/v1/auth/password/forgot", "/api/v1/auth/password/reset",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout"
    };
    private static final String[] SWAGGER = {"/api/docs/**", "/api/swagger-ui/**", "/api/swagger-ui.html"};

    private final AppProp appProp;
    private final Msg msg;
    private final JsonMapper jsonMapper;

    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            AppUserRepository userRepository) throws Exception {
        return http
                .securityMatcher("/api/**")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.POST, PUBLIC_POST).permitAll();
                    if (appProp.getWeb().isSwaggerEnabled()) {
                        auth.requestMatchers(SWAGGER).permitAll();
                    }
                    auth.requestMatchers("/api/v1/admin/**").hasRole("ADMIN");
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, ex) -> write(request, response, authError(request)))
                        .accessDeniedHandler((request, response, ex) ->
                                write(request, response, new ErrorMessageException("FORBIDDEN", HttpStatus.FORBIDDEN))))
                .addFilterBefore(new JwtFilter(jwtService, userRepository), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(appProp.getWeb().getCorsAllowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept-Language"));
        cors.setExposedHeaders(List.of("Retry-After"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    private ErrorMessageException authError(HttpServletRequest request) {
        return request.getAttribute(JwtFilter.ERROR_ATTRIBUTE) instanceof ErrorMessageException e
                ? e
                : new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
    }

    // advice filtr xatolarini ushlamaydi (handler yo'q), shuning uchun konvert shu yerda yoziladi
    private void write(HttpServletRequest request, HttpServletResponse response, ErrorMessageException e) throws IOException {
        ErrorDTO dto = new ErrorDTO(
                e.getStatus().value(), e.getCode(), msg.t("api.error." + e.getCode(), e.getArgs()), request.getRequestURI(), null);
        response.setStatus(e.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(jsonMapper.writeValueAsString(ResponseDTO.error(dto)));
    }
}
