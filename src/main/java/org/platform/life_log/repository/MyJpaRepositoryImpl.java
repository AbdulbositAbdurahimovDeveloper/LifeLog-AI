package org.platform.life_log.repository;

import jakarta.persistence.EntityManager;
import org.platform.life_log.exception.ErrorMessageException;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;
import org.springframework.http.HttpStatus;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
public class MyJpaRepositoryImpl<T, ID> extends SimpleJpaRepository<T, ID> implements MyJpaRepository<T, ID> {

    private final JpaEntityInformation<T, ?> entityInformation;

    public MyJpaRepositoryImpl(JpaEntityInformation<T, ?> entityInformation, EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityInformation = entityInformation;
    }

    @Override
    public T findByIdOrElseThrow(ID id) {
        return findById(id).orElseThrow(() -> new ErrorMessageException(
                "ENTITY_NOT_FOUND", HttpStatus.NOT_FOUND, entityInformation.getJavaType().getSimpleName(), String.valueOf(id)));
    }

    @Override
    public T findByIdOrElseThrow(ID id, String code) {
        return findById(id).orElseThrow(() -> new ErrorMessageException(code, HttpStatus.NOT_FOUND, String.valueOf(id)));
    }
}
