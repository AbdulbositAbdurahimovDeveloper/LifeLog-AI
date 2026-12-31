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
 * Kodli xatlar: email tasdiqlash va parolni tiklash.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VerificationMailer {

    // private static final String LINK_PATH = "/verify-email?token=";
    private static final String TEMPLATE_PATH = "mail/verify-email/%s.html";
    private static final String DEFAULT_TEMPLATE = "card";
    private static final String RESET_TEMPLATE_PATH = "mail/reset-password/card.html";

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final AppProp appProp;
    private final Msg msg;
    private String template;
    private String resetTemplate;

    // nomi xato yozilgan shablon birinchi xatda emas, ishga tushishda bilinsin
    @PostConstruct
    void loadTemplate() throws IOException {
        String name = appProp.getVerification().getMailTemplate();
        String path = TEMPLATE_PATH.formatted(StringUtils.hasText(name) ? name.trim() : DEFAULT_TEMPLATE);
        template = new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        resetTemplate = new ClassPathResource(RESET_TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
    }

    public void requireConfigured() {
        if (!StringUtils.hasText(mailProperties.getHost()) || appProp.getVerification().getMailFrom().isBlank()) {
            throw new ErrorMessageException("MAIL_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    public void send(long userId, String email, String code, String token) {
        // TODO havola xavfsizlik uchun olib tashlandi: birov begona emailni o'z akkauntiga yozsa, email egasi tugmani
        //  bosib shu akkauntga ulanib qolardi. Kerak bo'lsa qaytarish mumkin: shu metoddagi, LINK_PATH, ikkala HTML
        //  shablon va mail.verify.text dagi izohlar ochiladi. Avval mavjud akkauntga email ulashda havola yopilsin.
        // String link = appProp.getWeb().getAppUrl() + LINK_PATH + token;
        long minutes = appProp.getVerification().getCodeTtl().toMinutes();
        // kod mavzuda: bildirishnomada ko'rinadi va Gmail qayta yuborilgan xatlarni bitta zanjirga yig'maydi
        deliver(userId, email, msg.t("mail.verify.subject", code), msg.t("mail.verify.text", code, minutes),
                fill(template, code, minutes));
        // msg.t("mail.verify.text", code, link, minutes), fill(template, code, minutes).replace("{link}", link)
    }

    public void sendPasswordReset(long userId, String email, String code) {
        long minutes = appProp.getVerification().getCodeTtl().toMinutes();
        deliver(userId, email, msg.t("mail.reset.subject", code), msg.t("mail.reset.text", code, minutes),
                fill(resetTemplate, code, minutes));
    }

    private void deliver(long userId, String email, String subject, String text, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(appProp.getVerification().getMailFrom());
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(text, html);
            mailSender.send(message);
            log.info("Code email sent. userId={}", userId);
        } catch (MailException | MessagingException e) {
            // SMTP xabarida qabul qiluvchi manzili bo'lishi mumkin
            String reason = NestedExceptionUtils.getMostSpecificCause(e).toString().replace(email, "***");
            log.error("Code email failed. userId={}, error={}", userId, reason);
            throw new ErrorMessageException("MAIL_SEND_FAILED", HttpStatus.BAD_GATEWAY);
        }
    }

    private static String fill(String html, String code, long minutes) {
        return html
                .replace("{code}", code)
                .replace("{minutes}", String.valueOf(minutes));
    }
}
