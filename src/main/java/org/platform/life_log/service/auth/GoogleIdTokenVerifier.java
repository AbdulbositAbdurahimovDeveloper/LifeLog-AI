package org.platform.life_log.service.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.util.List;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Google ID token'ni rasmiy kutubxona bilan tekshiradi: imzo (Google JWKS, keshlanadi), aud == GOOGLE_CLIENT_ID,
 * iss (accounts.google.com), exp. Qo'shimcha: email_verified == true.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/19/26 10:00
 */
@Slf4j
@Component
public class GoogleIdTokenVerifier {

    public record GoogleIdentity(String sub, String email, String givenName, String picture) {
    }

    private final AppProp appProp;
    private volatile com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier delegate;

    public GoogleIdTokenVerifier(AppProp appProp) {
        this.appProp = appProp;
    }

    /** Tekshiruvdan o'tsa Google shaxsini qaytaradi; aks holda 401. */
    public GoogleIdentity verify(String idToken) {
        String clientId = appProp.getGoogle().getClientId();
        if (clientId == null || clientId.isBlank()) {
            throw new ErrorMessageException("GOOGLE_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
        GoogleIdToken.Payload p;
        try {
            GoogleIdToken token = verifier(clientId).verify(idToken);
            if (token == null) {
                throw invalid();
            }
            p = token.getPayload();
        } catch (ErrorMessageException e) {
            throw e;
        } catch (Exception e) {
            // token matni logga yozilmaydi
            log.warn("Google ID token verification failed. reason={}", e.getClass().getSimpleName());
            throw invalid();
        }
        if (!Boolean.TRUE.equals(p.getEmailVerified()) || p.getSubject() == null || p.getEmail() == null) {
            throw invalid();
        }
        return new GoogleIdentity(
                p.getSubject(), p.getEmail().trim().toLowerCase(Locale.ROOT),
                (String) p.get("given_name"), (String) p.get("picture"));
    }

    private com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier verifier(String clientId) {
        com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier v = delegate;
        if (v == null) {
            v = new com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(List.of(clientId))
                    .setIssuers(List.of("accounts.google.com", "https://accounts.google.com"))
                    .build();
            delegate = v;
        }
        return v;
    }

    private static ErrorMessageException invalid() {
        return new ErrorMessageException("INVALID_GOOGLE_LOGIN", HttpStatus.UNAUTHORIZED);
    }
}
