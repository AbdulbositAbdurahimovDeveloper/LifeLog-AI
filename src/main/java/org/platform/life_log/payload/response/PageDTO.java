package org.platform.life_log.payload.response;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
public record PageDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public PageDTO(List<T> content, Page<?> page) {
        this(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
