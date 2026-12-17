package org.platform.life_log.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Yangi repository'lar uchun umumiy base: topilmasa 404 tashlaydigan findByIdOrElseThrow.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
@NoRepositoryBean
public interface MyJpaRepository<T, ID> extends JpaRepository<T, ID> {

    /** Topilmasa ErrorMessageException("ENTITY_NOT_FOUND", 404, entityName, id). */
    T findByIdOrElseThrow(ID id);

    /** Topilmasa ErrorMessageException(code, 404, id). */
    T findByIdOrElseThrow(ID id, String code);
}
