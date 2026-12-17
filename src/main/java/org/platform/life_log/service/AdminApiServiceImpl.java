package org.platform.life_log.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.mapper.AdminMapper;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.payload.response.PageDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.AppSettingService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.ModelCatalogService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.contract.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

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

    private final UserService userService;
    private final PlanService planService;
    private final StatsService statsService;
    private final AppSettingService appSettings;
    private final DailyLimitService dailyLimit;
    private final AiSettingsService aiSettings;
    private final ModelCatalogService catalog;
    private final PriceService priceService;
    private final AdminMapper mapper;
    private final Clock clock;

    @Override
    public PageDTO<AdminDTO.UserDTO> users(int page, int size) {
        Page<AppUser> users = userService.list(page, size);
        return new PageDTO<>(mapper.toDTO(users.getContent()), users);
    }

    @Override
    public AdminDTO.UserDTO user(long id) {
        return mapper.toDTO(userService.get(id));
    }

    @Override
    public AdminDTO.UserDTO changeRole(AppUser admin, long id, AdminDTO.RoleDTO dto) {
        return mapper.toDTO(userService.changeRole(id, dto.getRole(), admin));
    }

    @Override
    public AdminDTO.UserDTO setLimit(long id, AdminDTO.LimitDTO dto) {
        userService.setDailyLimit(id, dto.getLimit());
        return user(id);
    }

    @Override
    public AdminDTO.UserDTO assignPlan(long id, AdminDTO.PlanDTO dto) {
        planService.assign(id, dto.getPlanCode(), dto.getExpiresAt());
        return user(id);
    }

    @Override
    public AdminDTO.StatsDTO stats(AppUser admin) {
        ZoneId zone = zone(admin);
        LocalDate today = today(admin);
        LocalDate monthStart = today.withDayOfMonth(1);
        List<AdminDTO.UserUsageDTO> top = statsService.topUsers(monthStart, today, zone, TOP_USERS).entrySet().stream()
                .map(e -> mapper.toDTO(e.getKey(), e.getValue()))
                .toList();
        return new AdminDTO.StatsDTO(
                statsService.overall(today, today, zone),
                statsService.overall(monthStart, today, zone),
                statsService.overall(EPOCH, today, zone),
                top,
                statsService.perModel(monthStart, today, zone));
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

    private ZoneId zone(AppUser admin) {
        return ZoneId.of(admin.getTimezone());
    }

    private LocalDate today(AppUser admin) {
        return LocalDate.now(clock.withZone(zone(admin)));
    }
}
