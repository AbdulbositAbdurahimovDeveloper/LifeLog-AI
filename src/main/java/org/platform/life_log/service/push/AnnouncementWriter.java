package org.platform.life_log.service.push;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.AiTurn.Speaker;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.UsageRecord;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.AiUsageService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * E'lon matnini admin ko'rsatmasi bo'yicha AI'ga yozdiradi. Hech kimga yubormaydi. Matn va ko'rsatma logga yozilmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/31/26 19:35
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnnouncementWriter {

    // notification.title va notification.body ustunlari
    private static final int MAX_TITLE = 100;
    private static final int MAX_BODY = 500;
    private static final String INVALID_JSON = "invalid_json";
    private static final String FIX = "Your previous reply was invalid. Reply again with ONE JSON object only: "
            + "{\"title\": \"...\", \"body\": \"...\"}. Both must be non-empty; title up to 100 characters, "
            + "body up to 500 characters. No markdown, no commentary.";

    private final String systemPrompt = load();

    private final AiClient aiClient;
    private final AiSettingsService settings;
    private final AiUsageService usage;
    private final JsonMapper jsonMapper;

    public record Text(String title, String body) {
    }

    public Text write(AppUser admin, String title, String body, String instruction) {
        ModelSelection model = settings.selectFor(admin).orElseThrow(AiNotConfiguredException::new);
        List<AiTurn> turns = new ArrayList<>();
        turns.add(turn(Speaker.USER, jsonMapper.createObjectNode()
                .put("title", title)
                .put("body", body)
                .put("instruction", instruction)
                .toString()));
        // ikkinchi urinish: AI o'zining yaroqsiz javobini tuzatadi
        for (int attempt = 1; attempt <= 2; attempt++) {
            AiCompletion completion = complete(admin, model, turns);
            Optional<Text> text = parse(completion.text());
            usage.record(new UsageRecord(admin, model, AiPurpose.ANNOUNCE, completion,
                    text.isPresent(), text.isPresent() ? null : INVALID_JSON, null));
            if (text.isPresent()) {
                return text.get();
            }
            log.warn("AI announcement is invalid. adminId={}, model={}, attempt={}", admin.getId(), model.model(), attempt);
            turns.add(turn(Speaker.ASSISTANT, completion.text()));
            turns.add(turn(Speaker.USER, FIX));
        }
        throw new AiUnavailableException("AI returned an invalid announcement twice. adminId=" + admin.getId());
    }

    private AiCompletion complete(AppUser admin, ModelSelection model, List<AiTurn> turns) {
        try {
            return aiClient.complete(model.provider(), new AiCall(model.model(), systemPrompt, List.copyOf(turns), true));
        } catch (AiHttpException e) {
            log.warn("AI announcement failed. adminId={}, provider={}, status={}, code={}",
                    admin.getId(), model.provider(), e.status(), e.code());
            usage.record(new UsageRecord(admin, model, AiPurpose.ANNOUNCE, null, false, e.code(), null));
            throw new AiUnavailableException("AI call failed. code=" + e.code());
        }
    }

    // Uzun matn kesilmaydi: yarim gap ketib qolmasin
    private Optional<Text> parse(String raw) {
        int from = raw.indexOf('{');
        int to = raw.lastIndexOf('}');
        if (from < 0 || to < from) {
            return Optional.empty();
        }
        try {
            JsonNode root = jsonMapper.readTree(raw.substring(from, to + 1));
            String title = root.path("title").asString("").trim();
            String body = root.path("body").asString("").trim();
            boolean valid = !title.isEmpty() && title.length() <= MAX_TITLE && !body.isEmpty() && body.length() <= MAX_BODY;
            return valid ? Optional.of(new Text(title, body)) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static AiTurn turn(Speaker speaker, String text) {
        return new AiTurn(speaker, text, List.of());
    }

    private static String load() {
        try {
            return new ClassPathResource("prompts/announcement-system.txt").getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Prompt resource is missing", e);
        }
    }
}
