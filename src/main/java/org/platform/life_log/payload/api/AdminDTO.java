package org.platform.life_log.payload.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.UsageSummary;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
public final class AdminDTO {

    // Telegram "Odamlar" bilan bir xil chegara
    public static final int MAX_USER_LIMIT = 10_000_000;
    public static final long MAX_POOL = 9_999_999_999L;
    // Telegram narx kiritish bilan bir xil chegara
    public static final String MAX_PRICE = "1000";

    private AdminDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class UserDTO {

        private Long id;
        private Long telegramId;
        private String email;
        private String username;
        private String firstName;
        private String lastName;
        private Role role;
        private String plan;
        private Instant planExpiresAt;
        // odamga qo'yilgan alohida kunlik token limiti, bo'lmasa null (tarif limiti ishlaydi)
        private Integer dailyAiLimit;
        private Instant createdAt;
        private Instant lastSeenAt;
        private boolean blocked;
        private LinkedDTO linked;
        // bugun ishlatilgan token
        private long usedToday;
    }

    public record LinkedDTO(boolean telegram, Long telegramId, boolean google, boolean hasPassword) {
    }

    public record UsageDTO(
            long usedToday,
            int effectiveDailyLimit,
            long monthTokens,
            long totalRequests,
            BigDecimal totalCostUsd,
            Instant lastRequestAt) {
    }

    public record CountsDTO(long meals, long weightEntries) {
    }

    // GET /admin/users/{id}: ro'yxat maydonlari + profil, sarf va hisoblagichlar
    @Getter
    @Setter
    @NoArgsConstructor
    public static class UserDetailDTO extends UserDTO {

        private Instant blockedAt;
        private String blockedReason;
        private ProfileDTO.ResponseDTO profile;
        private UsageDTO usage;
        private CountsDTO counts;
    }

    // Faqat berilgan maydonlar o'zgaradi; bo'sh lastName/username qiymatni olib tashlaydi
    @Getter
    @Setter
    @NoArgsConstructor
    public static class UpdateUserDTO {

        @Size(max = 100)
        private String firstName;

        @Size(max = 100)
        private String lastName;

        @Size(max = 100)
        private String username;

        @Email
        @Size(max = 254)
        private String email;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class BlockDTO {

        @NotNull
        private Boolean blocked;

        @Size(max = 500)
        private String reason;
    }

    // target null: AI yoki umumiy sozlama o'zgargan, yoxud odam o'chirilgan
    public record AuditDTO(
            Long id,
            Long adminId,
            String adminName,
            Long targetUserId,
            String targetName,
            AdminAction action,
            Map<String, Object> details,
            Instant createdAt) {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class RoleDTO {

        @NotNull
        private Role role;
    }

    // limit null — alohida limitni olib tashlash
    @Getter
    @Setter
    @NoArgsConstructor
    public static class LimitDTO {

        @Min(0)
        @Max(MAX_USER_LIMIT)
        private Integer limit;
    }

    // expiresAt null — muddatsiz
    @Getter
    @Setter
    @NoArgsConstructor
    public static class PlanDTO {

        @NotBlank
        @Size(max = 50)
        private String planCode;

        private Instant expiresAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class FreePoolDTO {

        @NotNull
        @Min(0)
        @Max(MAX_POOL)
        private Long tokens;
    }

    public record FreePoolResponseDTO(long tokens, long usedToday) {
    }

    public record UserUsageDTO(Long userId, String firstName, String username, UsageSummary usage) {
    }

    public record StatsDTO(
            UsageSummary today,
            UsageSummary yesterday,
            UsageSummary month,
            UsageSummary lastMonth,
            // o'tgan oyning shu kungacha bo'lgan qismi (oyning 1-kunidan bugungi kun raqamigacha)
            UsageSummary lastMonthToDate,
            UsageSummary total,
            List<UserUsageDTO> topUsers,
            Map<String, UsageSummary> perModel) {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CandidateDTO {

        @NotNull
        private AiProvider provider;

        @NotBlank
        @Size(max = 200)
        private String model;
    }

    // Narx 1M token uchun, USD; nomzod sinovdan o'tgan bo'lishi kerak
    @Getter
    @Setter
    @NoArgsConstructor
    public static class PriceDTO {

        @NotNull
        @DecimalMin("0")
        @DecimalMax(MAX_PRICE)
        private BigDecimal inputPerMillion;

        @NotNull
        @DecimalMin("0")
        @DecimalMax(MAX_PRICE)
        private BigDecimal outputPerMillion;
    }

    public record AiStatusDTO(AiSettingsView settings) {
    }

    public record CatalogDTO(AiProvider provider, List<String> models, int page, int totalPages) {

        public static CatalogDTO of(CatalogPage p) {
            return new CatalogDTO(p.provider(), p.ids(), p.page(), p.totalPages());
        }
    }
}
