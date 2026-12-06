package org.platform.life_log.service;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.FoodReference;
import org.platform.life_log.enums.FoodSource;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.ai.food.Per100g;
import org.platform.life_log.repository.FoodReferenceRepository;
import org.platform.life_log.service.contract.FoodReferenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
@Service
@RequiredArgsConstructor
public class FoodReferenceServiceImpl implements FoodReferenceService {

    private final FoodReferenceRepository foodReferenceRepository;

    // shortcut: find-then-insert poygada uk_food_reference_canonical_name'ga tushishi mumkin;
    // bot har foydalanuvchini ketma-ket qayta ishlaydi, parallel bo'lsa qulf qo'shiladi
    @Override
    @Transactional
    public Long recordAiEstimate(FoodItemEstimate e, String model, boolean fromLabel) {
        FoodReference ref = foodReferenceRepository.findByCanonicalName(e.canonicalName())
                .orElseGet(() -> create(e, fromLabel));
        if (ref.getId() != null && fromLabel) {
            applyPer100(ref, e.per100g());
            ref.setSource(FoodSource.LABEL);
            ref.setTrusted(true);
        }
        ref.setTimesUsed(ref.getTimesUsed() + 1);
        ref.setLastModel(model);
        return foodReferenceRepository.save(ref).getId();
    }

    @Override
    @Transactional
    public void recordUserCorrection(String canonicalName) {
        foodReferenceRepository.findByCanonicalName(canonicalName)
                .ifPresent(ref -> ref.setUserCorrectedCount(ref.getUserCorrectedCount() + 1));
    }

    private FoodReference create(FoodItemEstimate e, boolean fromLabel) {
        FoodReference ref = new FoodReference();
        ref.setCanonicalName(e.canonicalName());
        ref.setDisplayName(e.name());
        ref.setSource(fromLabel ? FoodSource.LABEL : FoodSource.AI);
        ref.setTrusted(fromLabel);
        applyPer100(ref, e.per100g());
        return ref;
    }

    private void applyPer100(FoodReference ref, Per100g per100g) {
        ref.setKcalPer100(per100g.kcal());
        ref.setProteinPer100(per100g.protein());
        ref.setFatPer100(per100g.fat());
        ref.setCarbsPer100(per100g.carbs());
    }
}
