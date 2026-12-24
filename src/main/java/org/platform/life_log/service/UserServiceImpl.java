package org.platform.life_log.service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.Role;
import org.platform.life_log.event.UserApprovedEvent;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.payload.records.UpsertResult;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.contract.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final AppUserRepository userRepository;
    private final AppProp appProp;
    private final PlanService planService;
    private final RefreshTokenService refreshTokens;
    private final AdminAuditService audit;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public UpsertResult upsertFromTelegram(User tg) {
        AppUser user = userRepository.findByTelegramId(tg.getId()).orElse(null);
        boolean created = user == null;
        if (created) {
            user = new AppUser();
            user.setTelegramId(tg.getId());
            user.setPlan(planService.free());
            user.setAccessRequestedAt(now());
        }
        user.setUsername(tg.getUserName());
        // Bor ismga tegilmaydi: uni admin yozgan yoki u Google'dan kelgan bo'lishi mumkin
        if (user.getFirstName() == null) {
            user.setFirstName(tg.getFirstName());
            if (user.getLastName() == null) {
                user.setLastName(tg.getLastName());
            }
        }
        user.setLanguageCode(tg.getLanguageCode());
        boolean envAdmin = isEnvAdmin(user);
        if (envAdmin) {
            user.setRole(Role.ADMIN);
        } else if (created) {
            // Tasdiqlash yo'q: yangi odam to'g'ridan-to'g'ri USER (tarifi FREE)
            user.setRole(Role.USER);
        }
        user = userRepository.save(user);
        if (created) {
            log.info("User created. userId={}, role={}", user.getId(), user.getRole());
            if (!envAdmin) {
                // Xush kelibsiz xabari va profil onboarding'i (OnboardingListener)
                events.publishEvent(new UserApprovedEvent(user.getId()));
            }
        }
        return new UpsertResult(user, created);
    }

    @Override
    public AppUser get(long userId) {
        return userRepository.findByIdOrElseThrow(userId);
    }

    @Override
    public boolean isEnvAdmin(AppUser user) {
        return user.getTelegramId() != null && appProp.getTelegram().getAdminIds().contains(user.getTelegramId());
    }

    @Override
    public List<AppUser> admins() {
        return userRepository.findAllByRole(Role.ADMIN);
    }

    @Override
    @Transactional
    public AppUser approve(long userId, AppUser admin) {
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        if (user.getRole() != Role.BLOCKED) {
            return user;
        }
        user.setRole(Role.USER);
        decide(user, admin);
        events.publishEvent(new UserApprovedEvent(userId));
        log.info("User approved. userId={}, adminId={}", userId, admin.getId());
        return user;
    }

    @Override
    @Transactional
    public AppUser reject(long userId, AppUser admin) {
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        decide(user, admin);
        log.info("User rejected. userId={}, adminId={}", userId, admin.getId());
        return user;
    }

    @Override
    @Transactional
    public AppUser changeRole(long userId, Role role, AppUser admin) {
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        if (isEnvAdmin(user)) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.ENV_ADMIN);
        }
        // aks holda admin o'zini panelsiz qoldiradi
        if (admin.getId().equals(userId) && role != Role.ADMIN) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.SELF);
        }
        if (user.getRole() == Role.ADMIN && role != Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.LAST_ADMIN);
        }
        Role from = user.getRole();
        boolean blocked = role == Role.BLOCKED && from != Role.BLOCKED;
        boolean unblocked = from == Role.BLOCKED && role != Role.BLOCKED;
        if (blocked) {
            user.setRoleBeforeBlock(from);
            user.setBlockedAt(now());
        } else if (unblocked) {
            user.setRoleBeforeBlock(null);
            user.setBlockedAt(null);
            user.setBlockedReason(null);
        }
        user.setRole(role);
        if (unblocked) {
            decide(user, admin);
            events.publishEvent(new UserApprovedEvent(userId));
        } else {
            userRepository.save(user);
        }
        if (blocked) {
            refreshTokens.revokeAll(userId);
        }
        if (from != role) {
            audit.record(admin, userId, AdminAction.ROLE_CHANGED, Map.of("from", from.name(), "to", role.name()));
        }
        log.info("User role changed. userId={}, role={}, adminId={}", userId, role, admin.getId());
        return user;
    }

    @Override
    @Transactional
    public void touch(AppUser user) {
        Instant now = now();
        userRepository.updateLastSeenAt(user.getId(), now);
        user.setLastSeenAt(now);
    }

    @Override
    public Page<AppUser> list(int page, int size) {
        return userRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, AbsLongEntity.Fields.createdAt)));
    }

    @Override
    @Transactional(readOnly = true)
    public PeopleCounts counts(Instant activeSince, Instant joinedSince) {
        return new PeopleCounts(
                userRepository.count(),
                userRepository.countByRole(Role.ADMIN),
                userRepository.countByRole(Role.USER),
                userRepository.countByRole(Role.BLOCKED),
                userRepository.countByLastSeenAtGreaterThanEqual(activeSince),
                userRepository.countByCreatedAtGreaterThanEqual(joinedSince));
    }

    @Override
    @Transactional
    public void setDailyLimit(long userId, Integer limit, AppUser admin) {
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        Integer from = user.getDailyAiLimit();
        if (Objects.equals(from, limit)) {
            return;
        }
        user.setDailyAiLimit(limit);
        userRepository.save(user);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", from);
        details.put("to", limit);
        audit.record(admin, userId, AdminAction.LIMIT_CHANGED, details);
        log.info("User limit changed. userId={}, limit={}, adminId={}", userId, limit, admin.getId());
    }

    private void decide(AppUser user, AppUser admin) {
        user.setAccessDecidedBy(admin);
        user.setAccessDecidedAt(now());
        userRepository.save(user);
    }

    private Instant now() {
        return clock.instant();
    }
}
