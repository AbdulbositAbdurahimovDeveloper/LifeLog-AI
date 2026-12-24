package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.InputKind;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.exception.NotFoodException;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.ai.food.Per100g;
import org.platform.life_log.repository.FoodReferenceRepository;
import org.platform.life_log.repository.MealRepository;
import org.platform.life_log.service.contract.FoodReferenceService;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.meal.MealQuestions;
import org.platform.life_log.service.meal.MealTypeResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealServiceImpl implements MealService {

    private static final Set<MealStatus> EDITABLE = EnumSet.of(MealStatus.DRAFT, MealStatus.SAVED);

    private final MealRepository mealRepository;
    private final FoodReferenceRepository foodReferenceRepository;
    private final FoodReferenceService foodReferenceService;
    private final MealQuestions questions;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    @Transactional
    public Meal createDraft(
            AppUser u,
            MealInputType type,
            String caption,
            AnalysisOutcome outcome,
            MealType mealType,
            Instant eatenAt) {
        ZonedDateTime local = eatenAt.atZone(ZoneId.of(u.getTimezone()));
        Meal meal = new Meal();
        meal.setUser(u);
        meal.setStatus(MealStatus.DRAFT);
        meal.setInputType(type);
        meal.setNote(caption);
        meal.setEatenAt(eatenAt);
        meal.setLocalDate(local.toLocalDate());
        meal.setMealType(mealType == null ? MealTypeResolver.resolve(local.toLocalTime()) : mealType);
        meal.setTestRun(outcome.model().candidate());
        applyModel(meal, outcome);
        appendAll(meal, outcome.result().items(), outcome);
        questions.replace(meal, outcome.result().questions());
        Meal saved = mealRepository.save(meal);
        log.info("Meal draft created. mealId={}, userId={}", saved.getId(), u.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Meal get(AppUser u, long mealId) {
        return load(u, mealId);
    }

    @Override
    @Transactional
    public Meal setBotMessageId(AppUser u, long mealId, long messageId) {
        Meal meal = load(u, mealId);
        meal.setBotMessageId(messageId);
        return meal;
    }

    @Override
    @Transactional
    public Meal applyGrams(AppUser u, long mealId, int position, BigDecimal grams, boolean correction) {
        Meal meal = loadEditable(u, mealId);
        MealItem item = itemAt(meal, position);
        item.setGrams(grams);
        item.setGramsSource(GramsSource.USER);
        item.setPortionConfidence(100);
        if (correction) {
            item.setUserCorrected(true);
            questions.skipNeedless(meal);
        }
        return meal;
    }

    @Override
    @Transactional
    public Meal advanceQuestion(AppUser u, long mealId) {
        Meal meal = loadEditable(u, mealId);
        questions.advance(meal);
        return meal;
    }

    @Override
    @Transactional
    public Meal applyAnswer(AppUser u, long mealId, int questionKey, AnalysisOutcome outcome) {
        Meal meal = loadEditable(u, mealId);
        if (MealAiService.questionKey(meal) != questionKey) {
            log.info("Answer dropped, meal changed meanwhile. mealId={}", mealId);
            return meal;
        }
        int asked = questions.current(meal).map(q -> q.itemIndex() + 1).orElse(0);
        List<FoodItemEstimate> estimates = outcome.result().items();
        Map<Integer, Integer> positions = positions(meal, estimates, true);
        if (!positions.containsValue(asked)) {
            log.warn("AI answer has no asked item. mealId={}, position={}", mealId, asked);
        }
        // Foydalanuvchi to'g'rilagan taomga faqat savol shu taom haqida bo'lsa tegiladi
        Map<MealItem, FoodItemEstimate> updates = new LinkedHashMap<>();
        positions.forEach((index, position) -> {
            MealItem item = itemAt(meal, position);
            if (!item.isUserCorrected() || position == asked) {
                updates.put(item, estimates.get(index));
            }
        });
        Map<String, Long> references = references(List.copyOf(updates.values()), outcome);
        updates.forEach((item, estimate) -> applyEstimate(item, estimate, references));
        applyModel(meal, outcome);
        meal.setQuestionsAsked(meal.getQuestionsAsked() + 1);
        questions.replace(meal, remap(outcome, positions));
        return meal;
    }

    @Override
    @Transactional
    public Meal renameItem(
            AppUser u,
            long mealId,
            int position,
            int round,
            AnalysisOutcome outcome) {
        Meal meal = loadUnchanged(u, mealId, round);
        MealItem item = itemAt(meal, position);
        List<FoodItemEstimate> estimates = outcome.result().items();
        Map<Integer, Integer> positions = positions(meal, estimates, false);
        // AI butun ro'yxat o'rniga faqat shu taomni qaytarishi mumkin
        if (estimates.size() == 1) {
            positions = Map.of(0, position);
        }
        FoodItemEstimate estimate = positions.entrySet().stream()
                .filter(e -> e.getValue() == position)
                .map(e -> estimates.get(e.getKey()))
                .findFirst()
                .orElseThrow(NotFoodException::new);
        foodReferenceService.recordUserCorrection(item.getCanonicalName());
        applyFood(item, estimate, references(List.of(estimate), outcome));
        item.setUserCorrected(true);
        meal.setQuestionsAsked(0);
        questions.replace(meal, remap(outcome, positions));
        return meal;
    }

    @Override
    @Transactional
    public Meal addItems(AppUser u, long mealId, int round, AnalysisOutcome outcome) {
        Meal meal = loadUnchanged(u, mealId, round);
        List<FoodItemEstimate> estimates = outcome.result().items();
        // Nom bo'yicha faqat butun ro'yxat qaytganda: aks holda "yana bitta non" eski non deb olinadi
        Map<Integer, Integer> positions = positions(meal, estimates, estimates.size() > meal.getItems().size());
        if (positions.size() == estimates.size()) {
            throw new NotFoodException();
        }
        List<FoodItemEstimate> added = new ArrayList<>();
        for (int i = 0; i < estimates.size(); i++) {
            if (!positions.containsKey(i)) {
                added.add(estimates.get(i));
                positions.put(i, meal.getItems().size() + added.size());
            }
        }
        appendAll(meal, added, outcome);
        meal.setQuestionsAsked(0);
        questions.replace(meal, remap(outcome, positions));
        return meal;
    }

    @Override
    @Transactional
    public Meal removeItem(AppUser u, long mealId, int position) {
        Meal meal = loadEditable(u, mealId);
        MealItem removed = itemAt(meal, position);
        // Bo'sh, 0 kkal ovqat qolmasin: butun ovqat cancel yoki delete bilan olib tashlanadi
        if (meal.getItems().size() == 1) {
            throw new ErrorMessageException("MEAL_LAST_ITEM", HttpStatus.CONFLICT);
        }
        meal.getItems().remove(removed);
        int next = 1;
        for (MealItem item : meal.getItems()) {
            item.setPosition(next++);
        }
        questions.itemRemoved(meal, position);
        return meal;
    }

    @Override
    @Transactional
    public Meal changeType(AppUser u, long mealId, MealType type) {
        Meal meal = loadEditable(u, mealId);
        meal.setMealType(type);
        return meal;
    }

    @Override
    @Transactional
    public Meal confirm(AppUser u, long mealId) {
        return transition(u, mealId, MealStatus.DRAFT, MealStatus.SAVED);
    }

    @Override
    @Transactional
    public Meal cancel(AppUser u, long mealId) {
        return transition(u, mealId, MealStatus.DRAFT, MealStatus.CANCELLED);
    }

    @Override
    @Transactional
    public Meal delete(AppUser u, long mealId) {
        return transition(u, mealId, MealStatus.SAVED, MealStatus.DELETED);
    }

    @Override
    @Transactional
    public int expireDrafts(Instant now) {
        Instant cutoff = now.minus(appProp.getMeal().getDraftTtl());
        return mealRepository.updateStatusCreatedBefore(MealStatus.DRAFT, MealStatus.CANCELLED, cutoff);
    }

    private Meal load(AppUser u, long mealId) {
        return mealRepository.findByIdAndUserId(mealId, u.getId())
                .orElseThrow(() -> new MealNotFoundException(mealId));
    }

    private Meal loadEditable(AppUser u, long mealId) {
        Meal meal = load(u, mealId);
        if (!EDITABLE.contains(meal.getStatus())) {
            throw new MealNotActiveException(mealId, meal.getStatus());
        }
        return meal;
    }

    // AI ishlayotganda ro'yxat o'zgargan bo'lsa javobdagi raqamlar boshqa taomga tushishi mumkin
    private Meal loadUnchanged(AppUser u, long mealId, int round) {
        Meal meal = loadEditable(u, mealId);
        if (meal.getClarificationRound() != round) {
            throw new MealNotActiveException(mealId, meal.getStatus());
        }
        return meal;
    }

    private Meal transition(AppUser u, long mealId, MealStatus from, MealStatus to) {
        Meal meal = load(u, mealId);
        if (meal.getStatus() == to) {
            return meal;
        }
        if (meal.getStatus() != from) {
            throw new MealNotActiveException(mealId, meal.getStatus());
        }
        meal.setStatus(to);
        log.info("Meal status changed. mealId={}, userId={}, status={}", mealId, u.getId(), to);
        return meal;
    }

    private MealItem itemAt(Meal meal, int position) {
        return meal.getItems().stream()
                .filter(item -> item.getPosition() == position)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No item at position " + position));
    }

    private void applyModel(Meal meal, AnalysisOutcome outcome) {
        meal.setProvider(outcome.model().provider());
        meal.setModel(outcome.model().model());
    }

    // Pozitsiyalar 1 dan boshlanadi va mavjud taomlardan davom etadi
    private void appendAll(Meal meal, List<FoodItemEstimate> estimates, AnalysisOutcome outcome) {
        Map<String, Long> references = references(estimates, outcome);
        for (FoodItemEstimate estimate : estimates) {
            MealItem item = new MealItem();
            item.setPosition(meal.getItems().size() + 1);
            applyEstimate(item, estimate, references);
            meal.addItem(item);
        }
    }

    private Map<String, Long> references(List<FoodItemEstimate> estimates, AnalysisOutcome outcome) {
        boolean fromLabel = outcome.result().kind() == InputKind.LABEL;
        return foodReferenceService.recordAiEstimates(estimates, outcome.model().model(), fromLabel);
    }

    /**
     * AI javobidagi taom indeksi -> ro'yxatdagi position: raqami bo'yicha, byName bo'lsa qolganlari nomi bo'yicha.
     * Ro'yxatda topilmagan taomlar natijaga kirmaydi.
     */
    private Map<Integer, Integer> positions(Meal meal, List<FoodItemEstimate> estimates, boolean byName) {
        Map<Integer, Integer> found = new HashMap<>();
        for (int i = 0; i < estimates.size(); i++) {
            Integer position = estimates.get(i).position();
            if (position != null
                    && position >= 1
                    && position <= meal.getItems().size()
                    && !found.containsValue(position)) {
                found.put(i, position);
            }
        }
        for (int i = 0; byName && i < estimates.size(); i++) {
            String name = estimates.get(i).canonicalName();
            if (!found.containsKey(i)) {
                int index = i;
                meal.getItems().stream()
                        .filter(item -> item.getCanonicalName().equals(name))
                        .map(MealItem::getPosition)
                        .filter(position -> !found.containsValue(position))
                        .findFirst()
                        .ifPresent(position -> found.put(index, position));
            }
        }
        return found;
    }

    private List<AiQuestion> remap(AnalysisOutcome outcome, Map<Integer, Integer> positions) {
        return outcome.result().questions().stream()
                .filter(q -> positions.containsKey(q.itemIndex()))
                .map(q -> q.withItemIndex(positions.get(q.itemIndex()) - 1))
                .toList();
    }

    private void applyEstimate(MealItem item, FoodItemEstimate estimate, Map<String, Long> references) {
        applyFood(item, estimate, references);
        if (item.getGramsSource() != GramsSource.USER) {
            item.setGrams(estimate.grams());
            item.setGramsSource(estimate.gramsSource());
            item.setPortionConfidence(estimate.portionConfidence());
        }
    }

    // Grammga tegmaydi
    private void applyFood(MealItem item, FoodItemEstimate estimate, Map<String, Long> references) {
        item.setName(estimate.name());
        item.setCanonicalName(estimate.canonicalName());
        applyPer100(item, estimate.per100g());
        item.setIdentificationConfidence(estimate.identificationConfidence());
        item.setFoodReference(foodReferenceRepository.getReferenceById(references.get(estimate.canonicalName())));
    }

    private void applyPer100(MealItem item, Per100g per100g) {
        item.setKcalPer100(per100g.kcal());
        item.setProteinPer100(per100g.protein());
        item.setFatPer100(per100g.fat());
        item.setCarbsPer100(per100g.carbs());
    }
}
