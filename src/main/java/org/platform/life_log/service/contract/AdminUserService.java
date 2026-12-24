package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.api.ProfileDTO;
import org.platform.life_log.payload.response.PageDTO;

/**
 * Admin paneldagi odam boshqaruvi: ko'rish, tahrirlash, bloklash, o'chirish. Hamma yozuvchi amal auditga yoziladi.
 * Odam topilmasa ErrorMessageException(USER_NOT_FOUND, 404).
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
public interface AdminUserService {

    /** Filtrlar ixtiyoriy (null); sort "createdAt|lastSeenAt|name[,asc|desc]". Yaroqsiz sortda IllegalArgumentException. */
    PageDTO<AdminDTO.UserDTO> list(int page, int size, String query, Role role, String plan, Boolean blocked, String sort);

    AdminDTO.UserDetailDTO detail(long id);

    /** EMAIL_TAKEN / USERNAME_TAKEN / USERNAME_FROM_TELEGRAM (409). Email o'zgarsa emailVerified=false bo'ladi. */
    AdminDTO.UserDetailDTO update(AppUser admin, long id, AdminDTO.UpdateUserDTO dto);

    /** Foydalanuvchining o'z PATCH /me/profile logikasi bilan bir xil (norma qayta hisoblanadi). */
    ProfileDTO.ResponseDTO updateProfile(AppUser admin, long id, ProfileDTO.UpdateDTO dto);

    /**
     * Bloklaganda seanslar bekor qilinadi, oldingi rol eslab qolinadi. O'zini va env-adminni bloklab bo'lmaydi
     * (ILLEGAL_ROLE_CHANGE), oxirgi adminni ham (LAST_ADMIN).
     */
    AdminDTO.UserDetailDTO setBlocked(AppUser admin, long id, AdminDTO.BlockDTO dto);

    void revokeSessions(AppUser admin, long id);

    /**
     * Bitta tranzaksiyada hammasi o'chadi; AI hisob-kitob loglari anonimlashtiriladi (user_id NULL).
     * R2'dagi rasm fayllari tranzaksiya muvaffaqiyatli tugagach o'chiriladi.
     * confirm odam id'siga teng bo'lmasa CONFIRMATION_REQUIRED, o'zini o'chirsa CANNOT_DELETE_SELF,
     * boshqa adminni o'chirsa CANNOT_DELETE_ADMIN (avval roli USER qilinadi).
     */
    void delete(AppUser admin, long id, String confirm);

    /** Oxirgi amallar, yangisi birinchi. */
    PageDTO<AdminDTO.AuditDTO> audit(long id, int page, int size);
}
