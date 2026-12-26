package org.platform.life_log.payload.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Auth endpoint'larining request va response DTO'lari.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
public final class AuthDTO {

    private AuthDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class RegisterDTO {

        @NotBlank
        @Email
        @Size(max = 254)
        private String email;

        // BCrypt 72 baytdan keyingisini e'tiborsiz qoldiradi
        @NotBlank
        @Size(min = 8, max = 72)
        private String password;

        @Size(max = 100)
        private String firstName;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LoginDTO {

        @NotBlank
        @Size(max = 254)
        private String email;

        @NotBlank
        @Size(max = 72)
        private String password;
    }

    // Telegram Login Widget qaytargan obyekt (snake_case nomlar ham qabul qilinadi)
    @Getter
    @Setter
    @NoArgsConstructor
    public static class TelegramLoginDTO {

        @NotNull
        private Long id;

        @Size(max = 255)
        @JsonAlias("first_name")
        private String firstName;

        @Size(max = 255)
        @JsonAlias("last_name")
        private String lastName;

        @Size(max = 255)
        private String username;

        @Size(max = 1000)
        @JsonAlias("photo_url")
        private String photoUrl;

        @NotNull
        @JsonAlias("auth_date")
        private Long authDate;

        @NotBlank
        @Size(max = 128)
        private String hash;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class TelegramWebAppDTO {

        // window.Telegram.WebApp.initData: xom query-string
        @NotBlank
        @Size(max = 8192)
        private String initData;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TelegramCodeDTO {

        private String requestId;
        // botni shu so'rov bilan ochadigan havola
        private String botUrl;
        // so'rov amal qilish muddati, soniya
        private long expiresIn;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class TelegramCodeVerifyDTO {

        @NotBlank
        @Size(max = 64)
        private String requestId;

        @NotBlank
        @Size(max = 32)
        private String code;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class GoogleLoginDTO {

        // Google ID token (JWT)
        @NotBlank
        @Size(max = 4096)
        private String idToken;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class RefreshDTO {

        @NotBlank
        @Size(max = 200)
        private String refreshToken;
    }

    // Telegram orqali kirgan odam keyin email+parol qo'shadi
    @Getter
    @Setter
    @NoArgsConstructor
    public static class CredentialsDTO {

        @NotBlank
        @Email
        @Size(max = 254)
        private String email;

        @NotBlank
        @Size(min = 8, max = 72)
        private String password;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PasswordDTO {

        @NotBlank
        @Size(max = 72)
        private String currentPassword;

        @NotBlank
        @Size(min = 8, max = 72)
        private String newPassword;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class VerifyEmailDTO {

        @NotBlank
        @Size(max = 254)
        private String email;

        @NotBlank
        @Size(max = 32)
        private String code;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class VerifyLinkDTO {

        // xatdagi havolaning token parametri
        @NotBlank
        @Size(max = 200)
        private String token;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ResendCodeDTO {

        @NotBlank
        @Size(max = 254)
        private String email;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ForgotPasswordDTO {

        @NotBlank
        @Email
        @Size(max = 254)
        private String email;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ResetPasswordDTO {

        @NotBlank
        @Size(max = 254)
        private String email;

        @NotBlank
        @Size(max = 32)
        private String code;

        @NotBlank
        @Size(min = 8, max = 72)
        private String newPassword;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CodeSentDTO {

        // kod amal qilish muddati, soniya
        private long expiresIn;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CodeDTO {

        @NotBlank
        @Size(max = 32)
        private String code;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerificationDTO {

        // true — emailga kod yuborildi va uni kiritish kerak
        private boolean verificationRequired;
        // kod amal qilish muddati, soniya
        private long expiresIn;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenDTO {

        private String accessToken;
        private String refreshToken;
        // access token amal qilish muddati, soniya
        private long expiresIn;
    }
}
