package org.platform.life_log.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.mapper.AdminMapper;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.DailyStat;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.service.contract.AdminApiService;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.AppSettingService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.ModelCatalogService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.contract.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
@Service
@RequiredArgsConstructor
public class AdminApiServiceImpl implements AdminApiService {

    // Telegram statistikasi va "Odamlar" kartasi bilan bir xil
    private static final LocalDate EPOCH = LocalDate.of(2000, 1, 1);
    private static final int TOP_USERS = 20;
    private static final int NEW_DAYS = 7;
    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 366;

    private final UserService userService;
    private final PlanService planService;
    private final StatsService statsService;
    private final AppSettingService appSettings;
    private final DailyLimitService dailyLimit;
    private final AiSettingsService aiSettings;
    private final ModelCatalogService catalog;
    private final PriceService priceService;
    private final AdminMapper mapper;
    private final AdminAuditService auditLog;
    private final RefreshTokenService refreshTokens;
    private final Clock clock;

    @Override
    @Transactional
    public AdminDTO.UserDTO changeRole(AppUser admin, long id, AdminDTO.RoleDTO dto) {
        // o'z rolini pasaytira olmaydi (aks holda admin o'zini panelsiz qoldiradi)
        if (admin.getId().equals(id) && dto.getRole() != Role.ADMIN) {
            throw new IllegalRoleChangeException(IllegalRoleChangeException.SELF);
        }
        Role from = userService.get(id).getRole();
        AppUser user = userService.changeRole(id, dto.getRole(), admin);
        if (user.getRole() == Role.BLOCKED && from != Role.BLOCKED) {
            refreshTokens.revokeAll(id);
        }
        auditLog.record(admin, id, AdminAction.ROLE_CHANGED, Map.of("from", from.name(), "to", user.getRole().name()));
        return summary(user);
    }

    @Override
    @Transactional
    public AdminDTO.UserDTO setLimit(AppUser admin, long id, AdminDTO.LimitDTO dto) {
        Integer from = userService.get(id).getDailyAiLimit();
        userService.setDailyLimit(id, dto.getLimit());
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", from);
        details.put("to", dto.getLimit());
        auditLog.record(admin, id, AdminAction.LIMIT_CHANGED, details);
        return summary(userService.get(id));
    }

    @Override
    @Transactional
    public AdminDTO.UserDTO assignPlan(AppUser admin, long id, AdminDTO.PlanDTO dto) {
        String from = userService.get(id).getPlan().getCode();
        planService.assign(id, dto.getPlanCode(), dto.getExpiresAt());
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", from);
        details.put("to", dto.getPlanCode());
        details.put("expiresAt", dto.getExpiresAt() == null ? null : dto.getExpiresAt().toString());
        auditLog.record(admin, id, AdminAction.PLAN_CHANGED, details);
        return summary(userService.get(id));
    }

    @Override
    public AdminDTO.StatsDTO stats(AppUser admin) {
        ZoneId zone = zone(admin);
        LocalDate today = today(admin);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate lastMonthStart = monthStart.minusMonths(1);
        List<AdminDTO.UserUsageDTO> top = statsService.topUsers(monthStart, today, zone, TOP_USERS).entrySet().stream()
                .map(e -> mapper.toDTO(e.getKey(), e.getValue()))
                .toList();
        return new AdminDTO.StatsDTO(
                statsService.overall(today, today, zone),
                statsService.overall(today.minusDays(1), today.minusDays(1), zone),
                statsService.overall(monthStart, today, zone),
                statsService.overall(lastMonthStart, monthStart.minusDays(1), zone),
                statsService.overall(lastMonthStart,
                        lastMonthStart.plusDays(Math.min(today.getDayOfMonth(), lastMonthStart.lengthOfMonth()) - 1L), zone),
                statsService.overall(EPOCH, today, zone),
                top,
                statsService.perModel(monthStart, today, zone));
    }

    @Override
    public List<DailyStat> dailyStats(AppUser admin, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : today(admin);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) + 1 > MAX_DAYS) {
            throw new ErrorMessageException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST);
        }
        return statsService.daily(start, end, zone(admin));
    }

    @Override
    public PeopleCounts peopleCounts(AppUser admin) {
        ZoneId zone = zone(admin);
        LocalDate today = today(admin);
        return userService.counts(
                today.atStartOfDay(zone).toInstant(),
                today.minusDays(NEW_DAYS - 1L).atStartOfDay(zone).toInstant());
    }

    @Override
    public AdminDTO.FreePoolResponseDTO freePool() {
        return new AdminDTO.FreePoolResponseDTO(appSettings.freePoolDailyTokens(), dailyLimit.poolUsedToday());
    }

    @Override
    public AdminDTO.FreePoolResponseDTO setFreePool(AdminDTO.FreePoolDTO dto) {
        appSettings.setFreePoolDailyTokens(dto.getTokens());
        return freePool();
    }

    @Override
    public AdminDTO.AiStatusDTO aiStatus() {
        return new AdminDTO.AiStatusDTO(aiSettings.view());
    }

    @Override
    public AdminDTO.CatalogDTO models(AppUser admin, AiProvider provider, String query, int page) {
        catalog.load(admin, provider);
        if (query != null && !query.isBlank()) {
            catalog.search(admin, query);
        }
        return AdminDTO.CatalogDTO.of(catalog.page(admin, page));
    }

    @Override
    public AdminDTO.AiStatusDTO setCandidate(AppUser admin, AdminDTO.CandidateDTO dto) {
        // faqat provayder katalogida bor model nomzod bo'ladi (Telegramdagi tanlov kabi)
        catalog.load(admin, dto.getProvider());
        CatalogPage found = catalog.search(admin, dto.getModel());
        if (found.expired() || !found.ids().contains(dto.getModel())) {
            throw new ErrorMessageException("REQUEST_INVALID", HttpStatus.BAD_REQUEST);
        }
        aiSettings.setCandidate(dto.getProvider(), dto.getModel(), admin);
        return aiStatus();
    }

    @Override
    public AdminDTO.AiStatusDTO startTest(AppUser admin) {
        aiSettings.startTestMode(admin);
        return aiStatus();
    }

    @Override
    public AdminDTO.AiStatusDTO stopTest(AppUser admin) {
        aiSettings.stopTestMode(admin);
        return aiStatus();
    }

    @Override
    public AdminDTO.AiStatusDTO activate(AppUser admin) {
        ModelSelection candidate = aiSettings.view().candidate();
        if (candidate != null && priceService.priceFor(candidate.provider(), candidate.model(), today(admin)).isEmpty()) {
            throw new ErrorMessageException("PRICE_REQUIRED", HttpStatus.CONFLICT);
        }
        aiSettings.activate(admin);
        return aiStatus();
    }

    @Override
    public AdminDTO.AiStatusDTO cancelCandidate(AppUser admin) {
        aiSettings.cancelCandidate(admin);
        aiSettings.stopTestMode(admin);
        return aiStatus();
    }

    @Override
    public AdminDTO.AiStatusDTO setPrice(AppUser admin, AdminDTO.PriceDTO dto) {
        AiSettingsView view = aiSettings.view();
        if (view.candidate() == null || !view.candidateTestOk()) {
            throw new ErrorMessageException("ILLEGAL_STATE", HttpStatus.CONFLICT);
        }
        priceService.saveManual(
                view.candidate().provider(), view.candidate().model(),
                dto.getInputPerMillion(), dto.getOutputPerMillion(), today(admin));
        return aiStatus();
    }

    private AdminDTO.UserDTO summary(AppUser user) {
        AdminDTO.UserDTO dto = mapper.toDTO(user);
        dto.setUsedToday(dailyLimit.usedToday(user));
        return dto;
    }

    private ZoneId zone(AppUser admin) {
        return ZoneId.of(admin.getTimezone());
    }

    private LocalDate today(AppUser admin) {
        return LocalDate.now(clock.withZone(zone(admin)));
    }
}
