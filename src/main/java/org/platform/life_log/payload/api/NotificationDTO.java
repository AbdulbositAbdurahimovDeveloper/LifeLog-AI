package org.platform.life_log.payload.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.AnnouncementAudience;
import org.platform.life_log.enums.NotificationType;
import org.springframework.util.StringUtils;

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

    /** Admin e'loni. link — sayt ichidagi sahifa (/today), tashqi manzil qabul qilinmaydi. */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class AnnounceDTO {

        @NotBlank
        @Size(max = 100)
        private String title;

        @NotBlank
        @Size(max = 500)
        private String body;

        @Size(max = 255)
        @Pattern(regexp = "/([^/\\\\\\s]\\S*)?")
        private String link;

        @NotNull
        private AnnouncementAudience audience;
    }

    /** Taxminiy yoki to'liq matn. prompt — AI uchun ko'rsatma, bo'sh bo'lsa AI chaqirilmaydi. */
    @Getter
    @Setter
    @NoArgsConstructor
    public static class DraftDTO {

        @Size(max = 100)
        private String title;

        @Size(max = 500)
        private String body;

        @Size(max = 1000)
        private String prompt;

        @AssertTrue(message = "title, body or prompt is required")
        @Schema(hidden = true)
        public boolean isFilled() {
            return StringUtils.hasText(title) || StringUtils.hasText(body) || StringUtils.hasText(prompt);
        }
    }

    @Getter
    @AllArgsConstructor
    public static class DraftResultDTO {

        private String title;
        private String body;
        private boolean aiUsed;
    }

    /** Xabar nechta odamning 🔔 iga va nechta qurilmaga boradi. */
    @Getter
    @AllArgsConstructor
    public static class ReachDTO {

        private long users;
        private long devices;
    }
}
