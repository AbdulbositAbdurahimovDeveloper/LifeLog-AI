package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
public interface JwtService {

    String accessToken(AppUser u);

    /** Access tokendan userId; yaroqsiz yoki eskirgan bo'lsa ErrorMessageException("UNAUTHORIZED", 401). */
    long userId(String accessToken);
}
