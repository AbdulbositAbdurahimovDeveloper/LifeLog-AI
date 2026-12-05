package org.platform.life_log.config.properties;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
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

    @Getter
    @Setter
    public static class Telegram {

        private String botToken;
        private String webhookSecret;
        private String baseUrl;
        private String apiUrl = "https://api.telegram.org";
        private List<Long> adminIds = List.of();
    }
}
