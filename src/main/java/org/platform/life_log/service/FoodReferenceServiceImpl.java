package org.platform.life_log.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.FoodSource;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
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

    // Nom tartibida: bir xil taomli ikki ovqat turli tartibda yozilsa, tranzaksiyalar bir-birini kutib qolardi
    @Override
    @Transactional
    public Map<String, Long> recordAiEstimates(List<FoodItemEstimate> estimates, String model, boolean fromLabel) {
        Map<String, Long> ids = new HashMap<>();
        estimates.stream()
                .sorted(Comparator.comparing(FoodItemEstimate::canonicalName))
                .forEach(e -> ids.put(e.canonicalName(), upsert(e, model, fromLabel)));
        return ids;
    }

    @Override
    @Transactional
    public void recordUserCorrection(String canonicalName) {
        foodReferenceRepository.incrementUserCorrected(canonicalName);
    }

    private Long upsert(FoodItemEstimate e, String model, boolean fromLabel) {
        return foodReferenceRepository.upsert(
                e.canonicalName(),
                e.name(),
                e.per100g().kcal(),
                e.per100g().protein(),
                e.per100g().fat(),
                e.per100g().carbs(),
                (fromLabel ? FoodSource.LABEL : FoodSource.AI).name(),
                fromLabel,
                model);
    }
}
