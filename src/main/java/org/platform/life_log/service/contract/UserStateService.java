package org.platform.life_log.service.contract;

import java.util.Map;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:22
 */
public interface UserStateService {

    void set(AppUser user, UserState state, Map<String, Object> payload);

    void clear(AppUser user);

    Map<String, Object> payload(AppUser user);
}
