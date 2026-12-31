package org.platform.life_log.payload.api;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.NotificationType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
public final class NotificationDTO {

    private NotificationDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ItemDTO {

        private Long id;
        private NotificationType type;
        private String title;
        private String body;
        private String link;
        private boolean read;
        private Instant createdAt;
    }

    @Getter
    @AllArgsConstructor
    public static class UnreadDTO {

        private long count;
    }
}
