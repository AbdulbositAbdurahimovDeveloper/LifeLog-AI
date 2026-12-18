package org.platform.life_log.config.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI chaqiradigan endpoint belgisi: odam bo'yicha qattiqroq cheklov (lifelog.web.rate-limit.ai-per-minute).
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface AiEndpoint {
}
