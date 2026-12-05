package org.platform.life_log.payload.records;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:12
 */
public record UpsertResult(AppUser user, boolean created) {}
