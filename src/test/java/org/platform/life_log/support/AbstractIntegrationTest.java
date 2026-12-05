package org.platform.life_log.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 15:09
 */
@Testcontainers
@SpringBootTest(properties = {
        "lifelog.telegram.base-url=",
        "lifelog.telegram.webhook-secret=test-secret",
        "lifelog.telegram.bot-token=test-token",
        "lifelog.telegram.admin-ids=1"
})
public abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);
}
