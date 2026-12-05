package org.platform.life_log.repository;

import java.sql.Timestamp;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:35
 */
@Repository
@RequiredArgsConstructor
public class ProcessedUpdateRepository {

    private final JdbcClient jdbc;

    /** true — update birinchi marta ko'rilmoqda. */
    public boolean markIfNew(long updateId) {
        return jdbc.sql("""
                        INSERT INTO telegram_update (update_id, received_at)
                        VALUES (:id, now())
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", updateId)
                .update() == 1;
    }

    public int deleteOlderThan(Instant threshold) {
        return jdbc.sql("DELETE FROM telegram_update WHERE received_at < :threshold")
                .param("threshold", Timestamp.from(threshold))
                .update();
    }
}
