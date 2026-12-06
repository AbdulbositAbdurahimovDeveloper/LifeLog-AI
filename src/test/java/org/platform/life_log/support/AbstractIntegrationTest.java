package org.platform.life_log.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 15:09
 */
@SpringBootTest(properties = {
        "lifelog.telegram.base-url=",
        "lifelog.telegram.webhook-secret=test-secret",
        "lifelog.telegram.bot-token=test-token",
        "lifelog.telegram.admin-ids=1",
        "lifelog.ai.openai-key=",
        "lifelog.ai.anthropic-key=",
        "lifelog.ai.gemini-key=",
        "lifelog.ai.openrouter-key=",
        "lifelog.s3.endpoint=",
        "lifelog.s3.bucket="
})
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    // Bitta JVM uchun bir marta ishga tushadi: context keshi bilan birga yashashi kerak
    static {
        POSTGRES.start();
        REDIS.start();
    }
}
