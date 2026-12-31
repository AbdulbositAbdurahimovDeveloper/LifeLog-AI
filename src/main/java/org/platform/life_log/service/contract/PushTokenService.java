package org.platform.life_log.service.contract;

import java.util.UUID;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.PushTokenDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
public interface PushTokenService {

    /** Shu seansdagi qurilma tokeni saqlanmagan yoki 24 soatdan beri yangilanmagan. */
    boolean isRequired(UUID sessionId);

    /** Tokenni shu seansga saqlaydi yoki yangilaydi. Seans yopilgan yoki noma'lum bo'lsa UNAUTHORIZED. */
    void save(AppUser u, UUID sessionId, PushTokenDTO.SaveDTO dto);

    /** Shu qurilmaga bildirishnoma bormaydi; boshqa qurilmalarga tegmaydi. */
    void delete(UUID sessionId);
}
