package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.ProfileDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
public interface ProfileApiService {

    ProfileDTO.ResponseDTO get(AppUser u);

    /** Faqat berilgan maydonlar o'zgaradi; keyin avtomatik norma qayta hisoblanadi (qo'lda bo'lmasa). */
    ProfileDTO.ResponseDTO update(AppUser u, ProfileDTO.UpdateDTO dto);

    ProfileDTO.LimitsDTO limits(AppUser u);
}
