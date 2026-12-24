package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.mapper.AdminMapper;
import org.platform.life_log.mapper.ProfileMapper;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.api.ProfileDTO;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.payload.response.PageDTO;
import org.platform.life_log.repository.AiUsageLogRepository;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.MealRepository;
import org.platform.life_log.repository.UserProfileRepository;
import org.platform.life_log.repository.WeightLogRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.AdminUserService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.ProfileApiService;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.utils.Emails;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final LocalDate EPOCH = LocalDate.of(2000, 1, 1);
    private static final String DEFAULT_SORT = "createdAt,desc";

    private final AppUserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final MealRepository mealRepository;
    private final WeightLogRepository weightRepository;
    private final AiUsageLogRepository usageRepository;
    private final ProfileApiService profileApi;
    private final ProfileService profileService;
    private final PlanService planService;
    private final DailyLimitService dailyLimit;
    private final StatsService statsService;
    private final RefreshTokenService refreshTokens;
    private final UserService userService;
    private final AdminAuditService audit;
    private final AttachmentStorage storage;
    private final AdminMapper mapper;
    private final ProfileMapper profileMapper;
    private final JdbcClient jdbc;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageDTO<AdminDTO.UserDTO> list(int page, int size, String query, Role role, String plan, Boolean blocked, String sort) {
        Specification<AppUser> filter = filter(query, role, plan, blocked);
        Page<AppUser> users = userRepository.findAll(filter, PageRequest.of(page, size, sort(sort)));
        List<AdminDTO.UserDTO> content = users.getContent().stream().map(u -> {
            AdminDTO.UserDTO dto = mapper.toDTO(u);
            dto.setUsedToday(dailyLimit.usedToday(u));
            return dto;
        }).toList();
        return new PageDTO<>(content, users);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDTO.UserDetailDTO detail(long id) {
        return detail(userRepository.findByIdOrElseThrow(id));
    }

    @Override
    @Transactional
    public AdminDTO.UserDetailDTO update(AppUser admin, long id, AdminDTO.UpdateUserDTO dto) {
        AppUser user = userRepository.findByIdOrElseThrow(id);
        Map<String, Object> changes = new LinkedHashMap<>();
        if (dto.getFirstName() != null) {
            String value = required(dto.getFirstName());
            change(changes, "firstName", user.getFirstName(), value);
            user.setFirstName(value);
        }
        if (dto.getLastName() != null) {
            String value = optional(dto.getLastName());
            change(changes, "lastName", user.getLastName(), value);
            user.setLastName(value);
        }
        if (dto.getUsername() != null) {
            String value = optional(dto.getUsername());
            // Telegram ulangan odamda username uning haqiqiy manzili; o'zgarmagan qiymat yuborilsa xato emas
            if (user.getTelegramId() != null && !Objects.equals(value, user.getUsername())) {
                throw new ErrorMessageException("USERNAME_FROM_TELEGRAM", HttpStatus.CONFLICT);
            }
            if (value != null && userRepository.existsByUsernameIgnoreCaseAndIdNot(value, id)) {
                throw new ErrorMessageException("USERNAME_TAKEN", HttpStatus.CONFLICT);
            }
            change(changes, "username", user.getUsername(), value);
            user.setUsername(value);
        }
        if (dto.getEmail() != null) {
            String value = Emails.normalize(required(dto.getEmail()));
            if (userRepository.existsByEmailAndIdNot(value, id)) {
                throw new ErrorMessageException("EMAIL_TAKEN", HttpStatus.CONFLICT);
            }
            if (!value.equals(user.getEmail())) {
                change(changes, "email", user.getEmail(), value);
                user.setEmail(value);
                // admin kiritgan email egasi tomonidan tasdiqlanmagan
                user.setEmailVerified(false);
            }
        }
        if (!changes.isEmpty()) {
            try {
                userRepository.saveAndFlush(user);
            } catch (DataIntegrityViolationException e) {
                // parallel so'rov xuddi shu emailni olib ulgurdi
                throw new ErrorMessageException("EMAIL_TAKEN", HttpStatus.CONFLICT);
            }
            audit.record(admin, id, AdminAction.USER_UPDATED, Map.of("changes", changes));
            log.info("Admin updated user. adminId={}, userId={}, fields={}", admin.getId(), id, changes.keySet());
        }
        return detail(user);
    }

    @Override
    @Transactional
    public ProfileDTO.ResponseDTO updateProfile(AppUser admin, long id, ProfileDTO.UpdateDTO dto) {
        AppUser user = userRepository.findByIdOrElseThrow(id);
        Map<String, Object> before = snapshot(profileApi.get(user));
        ProfileDTO.ResponseDTO result = profileApi.update(user, dto);
        Map<String, Object> after = snapshot(result);
        Map<String, Object> changes = new LinkedHashMap<>();
        after.forEach((field, value) -> change(changes, field, before.get(field), value));
        if (!changes.isEmpty()) {
            audit.record(admin, id, AdminAction.PROFILE_UPDATED, Map.of("changes", changes));
            log.info("Admin updated profile. adminId={}, userId={}, fields={}", admin.getId(), id, changes.keySet());
        }
        return result;
    }

    @Override
    @Transactional
    public AdminDTO.UserDetailDTO setBlocked(AppUser admin, long id, AdminDTO.BlockDTO dto) {
        AppUser user = userRepository.findByIdOrElseThrow(id);
        String reason = optional(dto.getReason());
        boolean wasBlocked = user.getRole() == Role.BLOCKED;
        if (Boolean.TRUE.equals(dto.getBlocked())) {
            if (wasBlocked) {
                return detail(user);
            }
            guardBlockable(admin, user);
            Role previous = user.getRole();
            user.setRoleBeforeBlock(previous);
            user.setRole(Role.BLOCKED);
            user.setBlockedAt(clock.instant());
            user.setBlockedReason(reason);
            userRepository.save(user);
            refreshTokens.revokeAll(id);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("previousRole", previous.name());
            details.put("reason", reason);
            audit.record(admin, id, AdminAction.USER_BLOCKED, details);
            log.info("Admin blocked user. adminId={}, userId={}", admin.getId(), id);
        } else if (wasBlocked) {
            Role restored = user.getRoleBeforeBlock() == null || user.getRoleBeforeBlock() == Role.BLOCKED
                    ? Role.USER
                    : user.getRoleBeforeBlock();
            user.setRole(restored);
            user.setRoleBeforeBlock(null);
            user.setBlockedAt(null);
            user.setBlockedReason(null);
            userRepository.save(user);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("restoredRole", restored.name());
            details.put("reason", reason);
            audit.record(admin, id, AdminAction.USER_UNBLOCKED, details);
            log.info("Admin unblocked user. adminId={}, userId={}", admin.getId(), id);
        }
        return detail(user);
    }

    @Override
    @Transactional
    public void revokeSessions(AppUser admin, long id) {
        userRepository.findByIdOrElseThrow(id);
        refreshTokens.revokeAll(id);
        audit.record(admin, id, AdminAction.SESSIONS_REVOKED, Map.of());
        log.info("Admin revoked sessions. adminId={}, userId={}", admin.getId(), id);
    }

    @Override
    @Transactional
    public void delete(AppUser admin, long id, String confirm) {
        AppUser user = userRepository.findByIdOrElseThrow(id);
        if (confirm == null || !confirm.trim().equals(String.valueOf(id))) {
            throw new ErrorMessageException("CONFIRMATION_REQUIRED", HttpStatus.BAD_REQUEST);
        }
        if (admin.getId().equals(id)) {
            throw new ErrorMessageException("CANNOT_DELETE_SELF", HttpStatus.CONFLICT);
        }
        // Avval USER'ga tushiriladi: oxirgi va env-adminni tushirib bo'lmaydi, demak ular o'chmaydi ham
        if (user.getRole() == Role.ADMIN || userService.isEnvAdmin(user)) {
            throw new ErrorMessageException("CANNOT_DELETE_ADMIN", HttpStatus.CONFLICT);
        }

        List<String> keys = jdbc.sql("select s3_key from attachment where uploaded_by = :id")
                .param("id", id).query(String.class).list();
        long meals = count("select count(*) from meal where user_id = :id", id);
        long weights = count("select count(*) from weight_log where user_id = :id", id);
        long usageRows = count("select count(*) from ai_usage_log where user_id = :id", id);

        update("delete from meal_attachment where meal_id in (select id from meal where user_id = :id)"
                + " or attachment_id in (select id from attachment where uploaded_by = :id)", id);
        update("delete from meal_item where meal_id in (select id from meal where user_id = :id)", id);
        // hisob-kitob uchun saqlanadi: odamdan ham, o'chirilgan ovqatdan ham uziladi
        update("update ai_usage_log set user_id = null, meal_id = null where user_id = :id", id);
        update("update ai_usage_log set meal_id = null where meal_id in (select id from meal where user_id = :id)", id);
        update("delete from meal where user_id = :id", id);
        update("delete from attachment where uploaded_by = :id", id);
        update("delete from weight_log where user_id = :id", id);
        update("delete from user_profile where user_id = :id", id);
        update("delete from refresh_token where user_id = :id", id);

        // target NULL: odam shu tranzaksiyada o'chadi; id details'da qoladi
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("userId", id);
        details.put("role", user.getRole().name());
        details.put("meals", meals);
        details.put("weightEntries", weights);
        details.put("photos", keys.size());
        details.put("aiUsageLogs", "anonymized");
        details.put("aiUsageLogsKept", usageRows);
        audit.record(admin, null, AdminAction.USER_DELETED, details);
        update("delete from app_user where id = :id", id);

        removeFilesAfterCommit(keys);
        log.info("Admin deleted user. adminId={}, userId={}, photos={}", admin.getId(), id, keys.size());
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<AdminDTO.AuditDTO> audit(long id, int page, int size) {
        userRepository.findByIdOrElseThrow(id);
        return audit.page(id, page, size);
    }

    private AdminDTO.UserDetailDTO detail(AppUser user) {
        AdminDTO.UserDetailDTO dto = mapper.toDetailDTO(user);
        dto.setBlockedAt(user.getBlockedAt());
        dto.setBlockedReason(user.getBlockedReason());
        long used = dailyLimit.usedToday(user);
        dto.setUsedToday(used);
        dto.setProfile(profile(user));
        dto.setUsage(usage(user, used));
        dto.setCounts(new AdminDTO.CountsDTO(
                mealRepository.countByUserIdAndStatus(user.getId(), MealStatus.SAVED),
                weightRepository.countByUserId(user.getId())));
        return dto;
    }

    // O'qish: profil qatori bo'lmasa yaratilmaydi, bo'sh profil qaytadi
    private ProfileDTO.ResponseDTO profile(AppUser user) {
        UserProfile p = profileRepository.findByUserId(user.getId()).orElseGet(UserProfile::new);
        Integer age = p.getBirthYear() == null ? null : profileService.age(p);
        return profileMapper.toDTO(p, user, age, null);
    }

    private AdminDTO.UsageDTO usage(AppUser user, long usedToday) {
        ZoneId zone = ZoneId.of(user.getTimezone());
        LocalDate today = LocalDate.now(clock.withZone(zone));
        UsageSummary month = statsService.forUser(user.getId(), today.withDayOfMonth(1), today, zone);
        UsageSummary total = statsService.forUser(user.getId(), EPOCH, today, zone);
        Instant last = usageRepository.lastRequestAt(user.getId()).orElse(null);
        BigDecimal cost = total.costUsd() == null && total.requests() == 0 ? BigDecimal.ZERO : total.costUsd();
        return new AdminDTO.UsageDTO(
                usedToday,
                planService.dailyTokenLimit(user),
                month.inputTokens() + month.outputTokens(),
                total.requests(),
                cost,
                last);
    }

    // O'zini, env-adminni va oxirgi adminni bloklab bo'lmaydi
    private void guardBlockable(AppUser admin, AppUser user) {
        if (admin.getId().equals(user.getId())) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.SELF);
        }
        if (userService.isEnvAdmin(user)) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.ENV_ADMIN);
        }
        if (user.getRole() == Role.ADMIN && userRepository.countByRole(Role.ADMIN) <= 1) {
            throw new ErrorMessageException("LAST_ADMIN", HttpStatus.CONFLICT);
        }
    }

    // Fayllar bazadan keyin o'chiriladi: rollback bo'lsa fayllar yo'qolmasin; xato o'chirishni buzmaydi
    private void removeFilesAfterCommit(List<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String key : keys) {
                    try {
                        storage.delete(key);
                    } catch (RuntimeException e) {
                        log.warn("Photo file not removed, orphaned in storage. key={}, error={}", key, e.getClass().getSimpleName());
                    }
                }
            }
        });
    }

    private long count(String sql, long id) {
        Long n = jdbc.sql(sql).param("id", id).query(Long.class).single();
        return n == null ? 0 : n;
    }

    private void update(String sql, long id) {
        jdbc.sql(sql).param("id", id).update();
    }

    private Specification<AppUser> filter(String query, Role role, String plan, Boolean blocked) {
        return (root, cq, cb) -> {
            List<jakarta.persistence.criteria.Predicate> all = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String q = query.trim().toLowerCase(Locale.ROOT);
                String like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                List<jakarta.persistence.criteria.Predicate> any = new ArrayList<>();
                any.add(cb.like(cb.lower(root.<String>get(AppUser.Fields.firstName)), like, '\\'));
                any.add(cb.like(cb.lower(root.<String>get(AppUser.Fields.lastName)), like, '\\'));
                any.add(cb.like(cb.lower(cb.concat(cb.concat(cb.coalesce(root.<String>get(AppUser.Fields.firstName), ""), " "),
                        cb.coalesce(root.<String>get(AppUser.Fields.lastName), ""))), like, '\\'));
                any.add(cb.like(cb.lower(root.<String>get(AppUser.Fields.username)), like, '\\'));
                any.add(cb.like(cb.lower(root.<String>get(AppUser.Fields.email)), like, '\\'));
                if (q.matches("\\d{1,18}")) {
                    any.add(cb.equal(root.get(AppUser.Fields.telegramId), Long.parseLong(q)));
                }
                all.add(cb.or(any.toArray(jakarta.persistence.criteria.Predicate[]::new)));
            }
            if (role != null) {
                all.add(cb.equal(root.get(AppUser.Fields.role), role));
            }
            if (plan != null && !plan.isBlank()) {
                all.add(cb.equal(cb.lower(root.<Object>get(AppUser.Fields.plan).<String>get("code")), plan.trim().toLowerCase(Locale.ROOT)));
            }
            if (blocked != null) {
                all.add(blocked
                        ? cb.equal(root.get(AppUser.Fields.role), Role.BLOCKED)
                        : cb.notEqual(root.get(AppUser.Fields.role), Role.BLOCKED));
            }
            return cb.and(all.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }

    private Sort sort(String raw) {
        String[] parts = (raw == null || raw.isBlank() ? DEFAULT_SORT : raw).split(",");
        Sort.Direction direction = parts.length > 1 ? Sort.Direction.fromString(parts[1].trim()) : Sort.Direction.ASC;
        List<Sort.Order> orders = new ArrayList<>();
        switch (parts[0].trim()) {
            case "createdAt" -> orders.add(new Sort.Order(direction, AbsLongEntity.Fields.createdAt));
            case "lastSeenAt" -> orders.add(new Sort.Order(direction, AppUser.Fields.lastSeenAt).nullsLast());
            case "name" -> {
                orders.add(new Sort.Order(direction, AppUser.Fields.firstName).ignoreCase().nullsLast());
                orders.add(new Sort.Order(direction, AppUser.Fields.lastName).ignoreCase().nullsLast());
            }
            default -> throw new IllegalArgumentException("Unknown sort field");
        }
        // bir xil qiymatlarda sahifalar o'zgarmasin
        orders.add(Sort.Order.desc("id"));
        return Sort.by(orders);
    }

    private Map<String, Object> snapshot(ProfileDTO.ResponseDTO p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sex", text(p.getSex()));
        map.put("age", p.getAge());
        map.put("heightCm", p.getHeightCm());
        map.put("weightKg", p.getWeightKg() == null ? null : p.getWeightKg().stripTrailingZeros().toPlainString());
        map.put("activity", text(p.getActivity()));
        map.put("goal", text(p.getGoal()));
        map.put("dailyTargetKcal", p.getDailyTargetKcal());
        map.put("targetManual", p.isTargetManual());
        map.put("timezone", p.getTimezone());
        map.put("reminderEnabled", p.isReminderEnabled());
        map.put("reminderTime", text(p.getReminderTime()));
        return map;
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private static void change(Map<String, Object> changes, String field, Object from, Object to) {
        if (!Objects.equals(from, to)) {
            Map<String, Object> pair = new LinkedHashMap<>();
            pair.put("from", from);
            pair.put("to", to);
            changes.put(field, pair);
        }
    }

    private static String required(String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new ErrorMessageException("REQUEST_INVALID", HttpStatus.BAD_REQUEST);
        }
        return trimmed;
    }

    private static String optional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
