package org.platform.life_log.config;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.config.security.AiEndpoint;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.service.auth.RateLimiter;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/**
 * Kirgan odam bo'yicha cheklovlar: umumiy (apiPerMinute) va @AiEndpoint uchun (aiPerMinute).
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@Configuration
@RequiredArgsConstructor
public class ApiWebConfig implements WebMvcConfigurer {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    private final RateLimiter rateLimiter;
    private final AppProp appProp;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(jakarta.servlet.http.HttpServletRequest request,
                                     jakarta.servlet.http.HttpServletResponse response,
                                     Object handler) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null || !(auth.getPrincipal() instanceof AppUser user)) {
                    return true;
                }
                AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
                rateLimiter.hit("api:" + user.getId(), limits.getApiPerMinute(), MINUTE);
                if (handler instanceof HandlerMethod method && method.hasMethodAnnotation(AiEndpoint.class)) {
                    rateLimiter.hit("ai:" + user.getId(), limits.getAiPerMinute(), MINUTE);
                }
                return true;
            }
        }).addPathPatterns("/api/**");
    }
}
