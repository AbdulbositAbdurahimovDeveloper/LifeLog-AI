package org.platform.life_log.service.ai.food;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.AiTurn.Speaker;
import org.platform.life_log.payload.ai.food.AnalysisContext;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
@Component
public class PromptFactory {

    private final String systemPrompt = load("prompts/food-analysis-system.txt");
    private final String fixJsonPrompt = load("prompts/fix-json.txt");

    public AiCall analysis(String model, AnalysisRequest req) {
        List<AiTurn> turns = new ArrayList<>();
        turns.add(new AiTurn(
                Speaker.USER,
                req.text() == null ? "" : req.text(),
                req.images() == null ? List.of() : req.images()));
        AnalysisContext context = req.context();
        if (context != null) {
            turns.add(new AiTurn(Speaker.ASSISTANT, context.previousJson(), List.of()));
            turns.add(new AiTurn(Speaker.USER, context.userAnswer(), List.of()));
        }
        return new AiCall(model, systemPrompt, turns, true);
    }

    /** Buzuq javobdan keyin: oldingi turnlar + ASSISTANT(buzuq javob) + USER("tuzat"). */
    public AiCall repair(AiCall previous, String badResponse) {
        List<AiTurn> turns = new ArrayList<>(previous.turns());
        turns.add(new AiTurn(Speaker.ASSISTANT, badResponse, List.of()));
        turns.add(new AiTurn(Speaker.USER, fixJsonPrompt, List.of()));
        return new AiCall(previous.model(), previous.systemPrompt(), turns, true);
    }

    public String fixJsonPrompt() {
        return fixJsonPrompt;
    }

    private static String load(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Prompt resource is missing: " + path, e);
        }
    }
}
