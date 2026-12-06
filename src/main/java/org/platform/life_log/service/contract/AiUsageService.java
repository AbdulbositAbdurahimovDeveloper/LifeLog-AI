package org.platform.life_log.service.contract;

import org.platform.life_log.payload.records.UsageRecord;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public interface AiUsageService {

    void record(UsageRecord record);
}
