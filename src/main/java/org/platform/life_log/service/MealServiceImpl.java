package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.HashMap;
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
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.ai.food.Per100g;
import org.platform.life_log.repository.FoodReferenceRepository;
import org.platform.life_log.repository.MealRepository;
import org.platform.life_log.service.contract.FoodReferenceService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.meal.MealTypeResolver;
import org.platform.life_log.service.meal.NutritionCalculator;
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
    private static final BigDecimal FULL_PORTION = BigDecimal.valueOf(100);

    private final MealRepository mealRepository;
    private final FoodReferenceRepository foodReferenceRepository;
    private final FoodReferenceService foodReferenceService;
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
        applyOutcomeMeta(meal, outcome);
        appendItems(meal, outcome);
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
        }
        return meal;
    }

    @Override
    @Transactional
    public Meal advanceQuestion(AppUser u, long mealId) {
        Meal meal = loadEditable(u, mealId);
        meal.setQuestionIndex(meal.getQuestionIndex() + 1);
        return meal;
    }

    @Override
    @Transactional
    public Meal replaceItems(AppUser u, long mealId, AnalysisOutcome outcome) {
        Meal meal = loadEditable(u, mealId);
        Map<String, BigDecimal> userGrams = new HashMap<>();
        meal.getItems().stream()
                .filter(item -> item.getGramsSource() == GramsSource.USER)
                .forEach(item -> userGrams.put(item.getCanonicalName(), item.getGrams()));
        meal.getItems().clear();
        appendItems(meal, outcome);
        meal.getItems().forEach(item -> keepUserGrams(item, userGrams));
        meal.setClarificationRound(meal.getClarificationRound() + 1);
        meal.setQuestionIndex(0);
        applyOutcomeMeta(meal, outcome);
        return meal;
    }

    @Override
    @Transactional
    public Meal renameItem(AppUser u, long mealId, int position, AnalysisOutcome per100Source) {
        Meal meal = loadEditable(u, mealId);
        MealItem item = itemAt(meal, position);
        FoodItemEstimate estimate = per100Source.result().items().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No item in per100 source"));
        String oldCanonicalName = item.getCanonicalName();
        item.setName(estimate.name());
        item.setCanonicalName(estimate.canonicalName());
        applyPer100(item, estimate.per100g());
        item.setUserCorrected(true);
        foodReferenceService.recordUserCorrection(oldCanonicalName);
        Long referenceId = foodReferenceService.recordAiEstimate(estimate, per100Source.model().model(), false);
        item.setFoodReference(foodReferenceRepository.getReferenceById(referenceId));
        return meal;
    }

    @Override
    @Transactional
    public Meal addItems(AppUser u, long mealId, AnalysisOutcome outcome) {
        Meal meal = loadEditable(u, mealId);
        appendItems(meal, outcome);
        return meal;
    }

    @Override
    @Transactional
    public Meal removeItem(AppUser u, long mealId, int position) {
        Meal meal = loadEditable(u, mealId);
        meal.getItems().remove(itemAt(meal, position));
        int next = 1;
        for (MealItem item : meal.getItems()) {
            item.setPosition(next++);
        }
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
    public Meal softDelete(AppUser u, long mealId) {
        return transition(u, mealId, MealStatus.SAVED, MealStatus.DELETED);
    }

    @Override
    @Transactional
    public int expireDrafts(Instant now) {
        Instant cutoff = now.minus(appProp.getMeal().getDraftTtl());
        return mealRepository.updateStatusCreatedBefore(MealStatus.DRAFT, MealStatus.CANCELLED, cutoff);
    }

    @Override
    @Transactional(readOnly = true)
    public int todayTotalKcal(AppUser u) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of(u.getTimezone())));
        List<MealItem> items = mealRepository
                .findByUserIdAndStatusAndLocalDate(u.getId(), MealStatus.SAVED, today)
                .stream()
                .flatMap(meal -> meal.getItems().stream())
                .toList();
        return NutritionCalculator.totals(items).kcal();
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

    private void applyOutcomeMeta(Meal meal, AnalysisOutcome outcome) {
        meal.setAiRawResponse(outcome.result().rawJson());
        meal.setProvider(outcome.model().provider());
        meal.setModel(outcome.model().model());
    }

    // Pozitsiyalar 1 dan boshlanadi va mavjud taomlardan davom etadi
    private void appendItems(Meal meal, AnalysisOutcome outcome) {
        boolean fromLabel = outcome.result().kind() == InputKind.LABEL;
        int position = meal.getItems().size() + 1;
        for (FoodItemEstimate estimate : outcome.result().items()) {
            MealItem item = new MealItem();
            item.setPosition(position++);
            item.setName(estimate.name());
            item.setCanonicalName(estimate.canonicalName());
            item.setGrams(estimate.grams());
            item.setGramsSource(estimate.gramsSource());
            applyPer100(item, estimate.per100g());
            item.setIdentificationConfidence(estimate.identificationConfidence());
            item.setPortionConfidence(estimate.portionConfidence());
            Long referenceId = foodReferenceService.recordAiEstimate(estimate, outcome.model().model(), fromLabel);
            item.setFoodReference(foodReferenceRepository.getReferenceById(referenceId));
            meal.addItem(item);
        }
    }

    private void keepUserGrams(MealItem item, Map<String, BigDecimal> userGrams) {
        BigDecimal grams = userGrams.get(item.getCanonicalName());
        if (grams != null) {
            item.setGrams(grams);
            item.setGramsSource(GramsSource.USER);
            item.setPortionConfidence(FULL_PORTION.intValue());
        }
    }

    private void applyPer100(MealItem item, Per100g per100g) {
        item.setKcalPer100(per100g.kcal());
        item.setProteinPer100(per100g.protein());
        item.setFatPer100(per100g.fat());
        item.setCarbsPer100(per100g.carbs());
    }
}
