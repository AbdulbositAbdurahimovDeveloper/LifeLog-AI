package org.platform.life_log.service;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.UserStateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:25
 */
@Service
@RequiredArgsConstructor
public class UserStateServiceImpl implements UserStateService {

    private final AppUserRepository userRepository;

    @Override
    @Transactional
    public void set(AppUser user, UserState state, Map<String, Object> payload) {
        userRepository.updateState(user.getId(), state, payload);
        user.setState(state);
        user.setStatePayload(payload);
    }

    @Override
    @Transactional
    public void clear(AppUser user) {
        set(user, UserState.IDLE, null);
    }

    @Override
    public Map<String, Object> payload(AppUser user) {
        return user.getStatePayload() == null ? Map.of() : user.getStatePayload();
    }
}
