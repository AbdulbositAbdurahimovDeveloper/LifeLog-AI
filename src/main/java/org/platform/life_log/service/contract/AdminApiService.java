package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.payload.response.PageDTO;

/**
 * Admin amallari: Telegramdagi "Odamlar", "Statistika" va "Model" menyulari bilan bir xil servislar va tekshiruvlar.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
public interface AdminApiService {

    PageDTO<AdminDTO.UserDTO> users(int page, int size);

    AdminDTO.UserDTO user(long id);

    /** Env-admin va oxirgi adminni o'zgartirib bo'lmaydi (IllegalRoleChangeException). */
    AdminDTO.UserDTO changeRole(AppUser admin, long id, AdminDTO.RoleDTO dto);

    AdminDTO.UserDTO setLimit(long id, AdminDTO.LimitDTO dto);

    /** Noma'lum yoki faol bo'lmagan tarifda IllegalArgumentException. */
    AdminDTO.UserDTO assignPlan(long id, AdminDTO.PlanDTO dto);

    AdminDTO.StatsDTO stats(AppUser admin);

    PeopleCounts peopleCounts(AppUser admin);

    AdminDTO.FreePoolResponseDTO freePool();

    AdminDTO.FreePoolResponseDTO setFreePool(AdminDTO.FreePoolDTO dto);

    AdminDTO.AiStatusDTO aiStatus();

    /** Provayder katalogi; query bo'lsa shu bo'yicha qidiriladi. */
    AdminDTO.CatalogDTO models(AppUser admin, AiProvider provider, String query, int page);

    /** Oxirgi yuklangan katalogdagi modelni nomzod qiladi. */
    AdminDTO.AiStatusDTO setCandidate(AppUser admin, AdminDTO.CandidateDTO dto);

    AdminDTO.AiStatusDTO startTest(AppUser admin);

    AdminDTO.AiStatusDTO stopTest(AppUser admin);

    /** Narxi yo'q bo'lsa PRICE_REQUIRED; sinovdan o'tmagan bo'lsa ILLEGAL_STATE. */
    AdminDTO.AiStatusDTO activate(AppUser admin);

    AdminDTO.AiStatusDTO cancelCandidate(AppUser admin);

    AdminDTO.AiStatusDTO setPrice(AppUser admin, AdminDTO.PriceDTO dto);
}
