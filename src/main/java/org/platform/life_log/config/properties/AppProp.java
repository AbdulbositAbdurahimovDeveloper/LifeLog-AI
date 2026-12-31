package org.platform.life_log.config.properties;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 15:05
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "lifelog")
public class AppProp {

    private Telegram telegram = new Telegram();
    private Google google = new Google();
    private Firebase firebase = new Firebase();
    private Verification verification = new Verification();
    private Ai ai = new Ai();
    private Meal meal = new Meal();
    private Norm norm = new Norm();
    private Web web = new Web();

    private Mobile mobile = new Mobile();

    @Getter
    @Setter
    public static class Mobile {

        // Android APK shu GitHub release'dan olinadi
        private String latestReleaseApi =
                "https://api.github.com/repos/AbdulbositAbdurahimovDeveloper/LifeLog-Ai-mobile/releases/latest";
        private String releasesUrl = "https://github.com/AbdulbositAbdurahimovDeveloper/LifeLog-Ai-mobile/releases/latest";
    }

    @Getter
    @Setter
    public static class Web {

        // HS256 kaliti, kamida 32 bayt; bo'sh bo'lsa ilova ishga tushmaydi
        private String jwtSecret = "";
        private Duration accessTtl = Duration.ofMinutes(15);
        private Duration refreshTtl = Duration.ofDays(30);
        private List<String> corsAllowedOrigins = List.of();
        private boolean swaggerEnabled;
        // Sayt manzili: botdagi "Ilovani ochish" (Mini App, https shart) va "Brauzerda ochish" tugmalari shu manzilga olib boradi
        private String appUrl = "https://lifelogai.abdulbosit.uz";
        private RateLimit rateLimit = new RateLimit();

        @Getter
        @Setter
        public static class RateLimit {

            private int loginPerEmailIp = 5;
            private int loginPerIp = 30;
            private Duration loginWindow = Duration.ofMinutes(15);
            // bot bergan /login kodi: hamma IP'dan birga xato urinishlar soni (loginWindow ichida)
            private int loginCodeFailures = 50;
            private int registerPerIp = 5;
            private Duration registerWindow = Duration.ofHours(1);
            // tasdiqlash xati: bitta emailga va bitta IP'dan
            private int verifySendPerEmail = 5;
            private int verifySendPerIp = 20;
            private Duration verifySendWindow = Duration.ofHours(1);
            private int aiPerMinute = 10;
            private int apiPerMinute = 120;
        }
    }

    @Getter
    @Setter
    public static class Norm {

        private int minAge = 18;
        private Map<ActivityLevel, BigDecimal> activityFactors = new HashMap<>();
        private Map<Goal, BigDecimal> goalFactors = new HashMap<>();
        private Map<Sex, Integer> loseFloor = new HashMap<>();
    }

    @Getter
    @Setter
    public static class Meal {

        private int maxPhotos = 5;
        private Duration albumWait = Duration.ofSeconds(2);
        // ishonch shundan past taom haqida savol beriladi (foiz)
        private int minConfidence = 80;
        private int maxQuestions = 3;
        private Duration draftTtl = Duration.ofHours(24);
    }

    @Getter
    @Setter
    public static class Telegram {

        private String botToken;
        private String webhookSecret;
        private String baseUrl;
        private String apiUrl = "https://api.telegram.org";
        private List<Long> adminIds = List.of();
    }

    @Getter
    @Setter
    public static class Google {

        // OAuth client ID (maxfiy emas); ID token'ning aud qiymati shunga teng bo'lishi shart
        private String clientId = "";
    }

    @Getter
    @Setter
    public static class Firebase {

        // Service account JSON faylining base64 ko'rinishi (maxfiy); bo'sh bo'lsa push o'chiq
        private String serviceAccount = "";
        private String apiUrl = "https://fcm.googleapis.com";
    }

    @Getter
    @Setter
    public static class Verification {

        private String mailFrom = "";
        // resources/mail/verify-email/<nom>.html
        private String mailTemplate = "card";
        private int codeLength = 6;
        private String codeChars = "0123456789";
        private Duration codeTtl = Duration.ofMinutes(5);
        // bitta kodga noto'g'ri urinishlar soni; tugasa yangi kod so'raladi
        private int maxAttempts = 5;
    }

    @Getter
    @Setter
    public static class Ai {

        private String openaiKey = "";
        private String anthropicKey = "";
        private String geminiKey = "";
        private String openrouterKey = "";
        private Duration timeout = Duration.ofSeconds(60);
        // AI'ga yuboriladigan rasmning uzun tomoni (px): token tejash
        private int imageMaxSide = 1024;
        private Map<String, String> baseUrls = new HashMap<>(Map.of(
                "openai", "https://api.openai.com/v1",
                "openrouter", "https://openrouter.ai/api/v1",
                "anthropic", "https://api.anthropic.com/v1",
                "gemini", "https://generativelanguage.googleapis.com/v1beta"));

        public String keyOf(AiProvider provider) {
            String key = switch (provider) {
                case OPENAI -> openaiKey;
                case ANTHROPIC -> anthropicKey;
                case GEMINI -> geminiKey;
                case OPENROUTER -> openrouterKey;
            };
            return key == null ? "" : key;
        }

        public String baseUrlOf(AiProvider provider) {
            return baseUrls.get(provider.name().toLowerCase(Locale.ROOT));
        }
    }
}
