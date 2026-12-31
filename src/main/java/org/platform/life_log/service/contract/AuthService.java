package org.platform.life_log.service.contract;

import java.util.UUID;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.payload.api.UserDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
public interface AuthService {

    /** Akkaunt ochadi va emailga kod yuboradi; tokenlar faqat email tasdiqlangandan keyin beriladi. */
    AuthDTO.VerificationDTO register(AuthDTO.RegisterDTO dto, String ip);

    AuthDTO.TokenDTO verifyEmail(AuthDTO.VerifyEmailDTO dto, String ip);

    /** Xatdagi havola tokeni bilan tasdiqlash. */
    AuthDTO.TokenDTO verifyEmailLink(AuthDTO.VerifyLinkDTO dto, String ip);

    void resendCode(AuthDTO.ResendCodeDTO dto, String ip);

    AuthDTO.TokenDTO login(AuthDTO.LoginDTO dto, String ip);

    /** Emailga parolni tiklash kodini yuboradi; akkaunt bor-yo'qligidan qat'i nazar javob bir xil. */
    AuthDTO.CodeSentDTO forgotPassword(AuthDTO.ForgotPasswordDTO dto, String ip);

    AuthDTO.TokenDTO resetPassword(AuthDTO.ResetPasswordDTO dto, String ip);

    AuthDTO.TokenDTO loginTelegram(AuthDTO.TelegramLoginDTO dto, String ip);

    AuthDTO.TokenDTO loginTelegramWebApp(AuthDTO.TelegramWebAppDTO dto, String ip);

    /** Mobil ilova uchun "Telegram bilan kirish" so'rovini ochadi. */
    AuthDTO.TelegramCodeDTO startTelegramCode(String ip);

    /** Bot bergan kodni tokenlarga almashtiradi. */
    AuthDTO.TokenDTO verifyTelegramCode(AuthDTO.TelegramCodeVerifyDTO dto, String ip);

    /** Botdagi "/login" kodini tokenlarga almashtiradi. */
    AuthDTO.TokenDTO loginTelegramCode(AuthDTO.CodeDTO dto, String ip);

    AuthDTO.TokenDTO loginGoogle(AuthDTO.GoogleLoginDTO dto, String ip);

    AuthDTO.TokenDTO refresh(AuthDTO.RefreshDTO dto);

    void logout(AuthDTO.RefreshDTO dto);

    void logoutAll(AppUser u);

    /** Telegram hisobi hech kimda yo'q bo'lsa ulaydi; band bo'lsa TELEGRAM_ALREADY_REGISTERED (birlashtirish yo'q). */
    void linkTelegram(AppUser u, AuthDTO.TelegramLoginDTO dto);

    /** Google hisobi hech kimda yo'q bo'lsa ulaydi; band bo'lsa GOOGLE_ALREADY_REGISTERED (birlashtirish yo'q). */
    void linkGoogle(AppUser u, AuthDTO.GoogleLoginDTO dto);

    /** Telegram orqali kirgan odamga email+parol qo'shadi; email tasdiqlanmagan bo'lsa avval kod yuboriladi. */
    AuthDTO.VerificationDTO setCredentials(AppUser u, AuthDTO.CredentialsDTO dto);

    void confirmCredentials(AppUser u, AuthDTO.CodeDTO dto);

    /** Parol almashadi va barcha seanslarni (refresh tokenlarni) bekor qiladi. */
    void changePassword(AppUser u, AuthDTO.PasswordDTO dto);

    UserDTO.MeDTO me(AppUser u, UUID sessionId);
}
