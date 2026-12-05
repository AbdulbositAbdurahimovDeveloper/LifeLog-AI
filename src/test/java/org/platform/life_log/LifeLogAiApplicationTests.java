package org.platform.life_log;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 15:00
 */
class LifeLogAiApplicationTests extends AbstractIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    StringRedisTemplate redis;

    @Autowired
    Clock clock;

    @Test
    void infrastructureIsReachable() {
        assertThat(jdbc.queryForObject("select current_setting('server_version_num')::int", Integer.class))
                .isGreaterThanOrEqualTo(180000);
        redis.opsForValue().set("lifelog:test", "ok");
        assertThat(redis.opsForValue().get("lifelog:test")).isEqualTo("ok");
        assertThat(clock).isNotNull();
    }

}
