package org.platform.life_log.payload.records;

import org.platform.life_log.enums.AiProvider;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:00
 */
public record ModelSelection(AiProvider provider, String model, boolean candidate) {}
