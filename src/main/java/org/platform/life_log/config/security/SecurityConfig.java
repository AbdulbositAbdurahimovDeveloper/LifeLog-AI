package org.platform.life_log.config.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:45
 */
@Configuration
public class SecurityConfig {

    private static final String WEBHOOK_PATH = "/telegram/webhook/**";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.ignoringRequestMatchers(WEBHOOK_PATH))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, WEBHOOK_PATH).permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}
