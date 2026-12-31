package org.platform.life_log.payload.api;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.Role;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
public final class UserDTO {

    private UserDTO() {
    }

    // Joriy odam: akkaunt, ulangan usullar, samarali tarif va bugungi token sarfi
    @Getter
    @Setter
    @NoArgsConstructor
    public static class MeDTO {

        private Long id;
        private Role role;
        private String firstName;
        private String email;
        private boolean telegramLinked;
        private boolean googleLinked;
        // faqat bor-yo'qligi: hash javobga chiqmaydi
        private boolean hasPassword;
        private String plan;
        private Instant planExpiresAt;
        private int dailyTokenLimit;
        private long usedToday;
        // true — bildirishnomaga ruxsat berilgan qurilma tokenini PUT /me/push-token ga yuborsin
        private boolean pushTokenRequired;
    }
}
