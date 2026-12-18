package org.platform.life_log.service.contract;

import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.MealDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * Web uchun ovqat amallari: yuklash, savolga javob, tahrir. Begona yoki mavjud bo'lmagan ovqat — MEAL_NOT_FOUND.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:30
 */
public interface MealApiService {

    /** photos bo'sh bo'lsa matnli; ovqat emas bo'lsa NotFoodException. */
    List<MealDTO.ResponseDTO> create(AppUser u, List<MultipartFile> photos, String text);

    MealDTO.ResponseDTO get(AppUser u, long id);

    MealDTO.ResponseDTO answer(AppUser u, long id, MealDTO.AnswerDTO dto);

    MealDTO.ResponseDTO skipQuestion(AppUser u, long id, int questionKey);

    MealDTO.ResponseDTO patchItem(AppUser u, long id, int position, MealDTO.ItemPatchDTO dto);

    MealDTO.ResponseDTO addItems(AppUser u, long id, MealDTO.AddItemDTO dto);

    MealDTO.ResponseDTO deleteItem(AppUser u, long id, int position);

    MealDTO.ResponseDTO setMealType(AppUser u, long id, MealDTO.MealTypeDTO dto);

    MealDTO.ResponseDTO confirm(AppUser u, long id);

    MealDTO.ResponseDTO cancel(AppUser u, long id);

    List<MealDTO.PhotoDTO> photos(AppUser u, long id);
}
