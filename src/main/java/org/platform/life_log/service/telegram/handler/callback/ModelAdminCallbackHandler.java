package org.platform.life_log.service.telegram.handler.callback;

import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.ModelCatalogService;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.session.ModelAdminFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:50
 */
@Component
@RequiredArgsConstructor
public class ModelAdminCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "a";
    private static final String PROVIDERS = "pv";
    private static final String PROVIDER = "pp";
    private static final String PAGE = "mp";
    private static final String SELECT = "ms";
    private static final String SEARCH = "mq";
    private static final String TEST = "mt";
    private static final String STOP_TEST = "mx";
    private static final String ACTIVATE = "ma";
    private static final String CANCEL = "mc";
    private static final String STATUS = "st";
    private static final String NOOP = "np";

    private final AiSettingsService settingsService;
    private final ModelCatalogService catalogService;
    private final PriceService priceService;
    private final UserStateService stateService;
    private final ModelAdminFlow flow;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public String prefix() {
        return PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        if (!ctx.isAdmin()) {
            return msg.t("admin.forbidden");
        }
        AppUser u = ctx.user();
        long chatId = ctx.chatId();
        MessageRef at = MessageRef.of(ctx);
        try {
            return switch (data.arg(0)) {
                case PROVIDERS -> {
                    flow.providers(chatId, at);
                    yield null;
                }
                case PROVIDER -> provider(
                        u,
                        chatId,
                        at,
                        AiProvider.valueOf(data.arg(1)));
                case PAGE -> catalog(
                        chatId,
                        at,
                        catalogService.page(u, listId(data, 2), data.intArg(1)),
                        true);
                case SELECT -> select(
                        u,
                        chatId,
                        at,
                        listId(data, 2),
                        data.intArg(1));
                case SEARCH -> {
                    stateService.set(u, UserState.ADMIN_MODEL_SEARCH, Map.of("list", listId(data, 1)));
                    api.sendMessage(chatId, msg.t("admin.search_prompt"), null);
                    yield null;
                }
                case TEST -> test(u, chatId, at);
                case STOP_TEST -> {
                    settingsService.stopTestMode(u);
                    flow.status(u, chatId, at);
                    yield null;
                }
                case ACTIVATE -> activate(u, chatId, at);
                case CANCEL -> {
                    settingsService.cancelCandidate(u);
                    settingsService.stopTestMode(u);
                    flow.status(u, chatId, at);
                    yield null;
                }
                case STATUS -> {
                    flow.status(u, chatId, at);
                    yield null;
                }
                case NOOP -> null;
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            // Eskirgan yoki soxta callback (noma'lum provayder yoki raqam)
            return msg.t("meal.stale");
        }
    }

    // Ro'yxat belgisi yo'q eski tugma: bunday ro'yxat topilmaydi va "eskirdi" deyiladi
    private String listId(CallbackData data, int i) {
        return data.args().size() > i ? data.arg(i) : "";
    }

    private String provider(
            AppUser u,
            long chatId,
            MessageRef at,
            AiProvider provider) {
        try {
            return catalog(
                    chatId,
                    at,
                    catalogService.load(u, provider),
                    false);
        } catch (AiHttpException e) {
            return msg.t("admin.catalog_error", String.valueOf(e.code()));
        }
    }

    // paging: shu provayderning keyingi sahifasi (rasm joyida qoladi); aks holda provayder rasmi ham almashadi
    private String catalog(
            long chatId,
            MessageRef at,
            CatalogPage page,
            boolean paging) {
        if (page.expired()) {
            flow.providers(chatId, at);
            return msg.t("admin.catalog_expired");
        }
        if (paging) {
            flow.catalogPage(chatId, at, page);
        } else {
            flow.catalog(chatId, at, page);
        }
        return null;
    }

    private String select(
            AppUser u,
            long chatId,
            MessageRef at,
            String listId,
            int index) {
        Optional<AiProvider> provider = catalogService.provider(u, listId);
        Optional<String> model = catalogService.select(u, listId, index);
        if (provider.isEmpty() || model.isEmpty()) {
            flow.providers(chatId, at);
            return msg.t("admin.catalog_expired");
        }
        settingsService.setCandidate(provider.get(), model.get(), u);
        flow.status(u, chatId, at);
        return null;
    }

    private String test(
            AppUser u,
            long chatId,
            MessageRef at) {
        try {
            settingsService.startTestMode(u);
        } catch (IllegalStateException e) {
            return msg.t("admin.no_candidate");
        }
        flow.status(u, chatId, at);
        return msg.t("admin.test_mode_on");
    }

    private String activate(
            AppUser u,
            long chatId,
            MessageRef at) {
        AiSettingsView view = settingsService.view();
        ModelSelection candidate = view.candidate();
        if (candidate == null || !view.candidateTestOk()) {
            return msg.t("admin.test_required");
        }
        boolean priced = priceService.priceFor(
                candidate.provider(),
                candidate.model(),
                flow.today(u)).isPresent();
        if (!priced) {
            stateService.set(
                    u,
                    UserState.ADMIN_PRICE_INPUT,
                    Map.of(
                            "provider",
                            candidate.provider().name(),
                            "model",
                            candidate.model()));
            api.sendMessage(chatId, msg.t("admin.price_prompt", candidate.model()), null);
            return null;
        }
        try {
            settingsService.activate(u);
        } catch (IllegalStateException e) {
            return msg.t("admin.test_required");
        }
        flow.status(u, chatId, at);
        return msg.t("admin.activated", candidate.model());
    }
}
