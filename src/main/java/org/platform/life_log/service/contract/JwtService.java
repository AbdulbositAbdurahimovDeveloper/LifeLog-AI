package org.platform.life_log.service.contract;

import java.util.UUID;
import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
public interface JwtService {

    /** sessionId — login seansi (refresh token familyId). */
    String accessToken(AppUser u, UUID sessionId);

    /** Access token ichidagi odam va seans; yaroqsiz yoki eskirgan bo'lsa ErrorMessageException("UNAUTHORIZED", 401). */
    Access parse(String accessToken);

    /** sessionId null — seans raqami qo'shilishidan oldin berilgan token. */
    record Access(long userId, UUID sessionId) {
    }
}
