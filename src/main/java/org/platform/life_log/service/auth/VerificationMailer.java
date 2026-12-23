package org.platform.life_log.service.auth;

import jakarta.annotation.PostConstruct;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.utils.Msg;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Tasdiqlash xati: kod va sayt havolasi bitta xatda.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VerificationMailer {

    private static final String LINK_PATH = "/verify-email?token=";
    private static final String TEMPLATE_PATH = "mail/verify-email/%s.html";
    private static final String DEFAULT_TEMPLATE = "card";

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final AppProp appProp;
    private final Msg msg;
    private String template;

    // nomi xato yozilgan shablon birinchi xatda emas, ishga tushishda bilinsin
    @PostConstruct
    void loadTemplate() throws IOException {
        String name = appProp.getVerification().getMailTemplate();
        String path = TEMPLATE_PATH.formatted(StringUtils.hasText(name) ? name.trim() : DEFAULT_TEMPLATE);
        template = new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
    }

    public void requireConfigured() {
        if (!StringUtils.hasText(mailProperties.getHost()) || appProp.getVerification().getMailFrom().isBlank()) {
            throw new ErrorMessageException("MAIL_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public void send(long userId, String email, String code, String token) {
        String link = appProp.getWeb().getAppUrl() + LINK_PATH + token;
        long minutes = appProp.getVerification().getCodeTtl().toMinutes();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(appProp.getVerification().getMailFrom());
            helper.setTo(email);
            // kod mavzuda: bildirishnomada ko'rinadi va Gmail qayta yuborilgan xatlarni bitta zanjirga yig'maydi
            helper.setSubject(msg.t("mail.verify.subject", code));
            helper.setText(msg.t("mail.verify.text", code, link, minutes), html(code, link, minutes));
            mailSender.send(message);
            log.info("Verification email sent. userId={}", userId);
        } catch (MailException | MessagingException e) {
            // SMTP xabarida qabul qiluvchi manzili bo'lishi mumkin
            String reason = NestedExceptionUtils.getMostSpecificCause(e).toString().replace(email, "***");
            log.error("Verification email failed. userId={}, error={}", userId, reason);
            throw new ErrorMessageException("MAIL_SEND_FAILED", HttpStatus.BAD_GATEWAY);
        }
    }

    private String html(String code, String link, long minutes) {
        return template
                .replace("{code}", code)
                .replace("{link}", link)
                .replace("{minutes}", String.valueOf(minutes));
    }
}
