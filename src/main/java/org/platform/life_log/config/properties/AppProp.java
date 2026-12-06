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
    private Ai ai = new Ai();
    private Meal meal = new Meal();
    private S3 s3 = new S3();
    private Norm norm = new Norm();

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
    public static class S3 {

        private String region = "us-east-1";
        private String bucket = "";
        private String accessKey = "";
        private String secretKey = "";
        private String endpoint = "";
    }

    @Getter
    @Setter
    public static class Meal {

        private int maxPhotos = 5;
        private Duration albumWait = Duration.ofSeconds(2);
        private int maxClarificationRounds = 2;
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
    public static class Ai {

        private String openaiKey = "";
        private String anthropicKey = "";
        private String geminiKey = "";
        private String openrouterKey = "";
        private int dailyLimitPerUser = 50;
        private Duration timeout = Duration.ofSeconds(60);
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
