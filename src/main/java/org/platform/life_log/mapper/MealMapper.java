package org.platform.life_log.mapper;

import java.util.List;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.api.MealDTO;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.meal.NutritionCalculator;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:30
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, imports = {NutritionCalculator.class, MealAiService.class})
public interface MealMapper {

    @Mapping(target = "totals", expression = "java(NutritionCalculator.totals(meal.getItems()))")
    @Mapping(target = "currentQuestion", expression = "java(mealAi.currentQuestion(meal).map(q -> toDTO(q, meal)).orElse(null))")
    MealDTO.ResponseDTO toDTO(Meal meal, @Context MealAiService mealAi);

    List<MealDTO.ResponseDTO> toDTO(List<Meal> meals, @Context MealAiService mealAi);

    @Mapping(target = "kcal", expression = "java(NutritionCalculator.itemKcal(item))")
    @Mapping(target = "confidence", expression = "java(NutritionCalculator.confidence(item.getIdentificationConfidence(), item.getPortionConfidence()))")
    MealDTO.ItemDTO toDTO(MealItem item);

    @Mapping(target = "optionLabels", expression = "java(question.optionLabels())")
    @Mapping(target = "key", expression = "java(MealAiService.questionKey(meal))")
    MealDTO.QuestionDTO toDTO(AiQuestion question, Meal meal);
}
