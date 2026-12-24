package org.platform.life_log.service.contract;

import java.time.LocalDate;
import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.records.DailyStat;
import org.platform.life_log.payload.records.PeopleCounts;

/**
 * Admin amallari: Telegramdagi "Odamlar", "Statistika" va "Model" menyulari bilan bir xil servislar va tekshiruvlar.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
public interface AdminApiService {

    /** Env-admin, oxirgi admin va adminning o'z roli pasaytirilmaydi (IllegalRoleChangeException). BLOCKED seanslarni bekor qiladi. */
    AdminDTO.UserDTO changeRole(AppUser admin, long id, AdminDTO.RoleDTO dto);

    AdminDTO.UserDTO setLimit(AppUser admin, long id, AdminDTO.LimitDTO dto);

    /** Noma'lum yoki faol bo'lmagan tarifda IllegalArgumentException. */
    AdminDTO.UserDTO assignPlan(AppUser admin, long id, AdminDTO.PlanDTO dto);

    AdminDTO.StatsDTO stats(AppUser admin);

    /** from/to bo'lmasa oxirgi 7 kun (bugun bilan). from > to yoki 366 kundan katta oraliqda VALIDATION_FAILED. */
    List<DailyStat> dailyStats(AppUser admin, LocalDate from, LocalDate to);

    PeopleCounts peopleCounts(AppUser admin);

    AdminDTO.FreePoolResponseDTO freePool();

    AdminDTO.FreePoolResponseDTO setFreePool(AppUser admin, AdminDTO.FreePoolDTO dto);

    AdminDTO.AiStatusDTO aiStatus();

    /** Provayder katalogi; query bo'lsa shu bo'yicha qidiriladi. */
    AdminDTO.CatalogDTO models(AiProvider provider, String query, int page);

    /** Provayder katalogidagi modelni nomzod qiladi; katalogda bo'lmasa REQUEST_INVALID. */
    AdminDTO.AiStatusDTO setCandidate(AppUser admin, AdminDTO.CandidateDTO dto);

    AdminDTO.AiStatusDTO startTest(AppUser admin);

    AdminDTO.AiStatusDTO stopTest(AppUser admin);

    /** Narxi yo'q bo'lsa PRICE_REQUIRED; sinovdan o'tmagan bo'lsa ILLEGAL_STATE. */
    AdminDTO.AiStatusDTO activate(AppUser admin);

    AdminDTO.AiStatusDTO cancelCandidate(AppUser admin);

    AdminDTO.AiStatusDTO setPrice(AppUser admin, AdminDTO.PriceDTO dto);
}
