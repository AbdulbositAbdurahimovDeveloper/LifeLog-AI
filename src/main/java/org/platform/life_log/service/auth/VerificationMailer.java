package org.platform.life_log.service.auth;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.utils.Msg;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.core.NestedExceptionUtils;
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

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final AppProp appProp;
    private final Msg msg;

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
            helper.setSubject(msg.t("mail.verify.subject"));
            helper.setText(msg.t("mail.verify.text", code, link, minutes), msg.t("mail.verify.html", code, link, minutes));
            mailSender.send(message);
            log.info("Verification email sent. userId={}", userId);
        } catch (MailException | MessagingException e) {
            // SMTP xabarida qabul qiluvchi manzili bo'lishi mumkin
            String reason = NestedExceptionUtils.getMostSpecificCause(e).toString().replace(email, "***");
            log.error("Verification email failed. userId={}, error={}", userId, reason);
            throw new ErrorMessageException("MAIL_SEND_FAILED", HttpStatus.BAD_GATEWAY);
        }
    }
}
