package org.platform.life_log.service.storage.contract;

import java.time.Duration;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
public interface AttachmentStorage {

    void put(String key, byte[] bytes, String mimeType);

    byte[] get(String key);

    /** Vaqtinchalik o'qish havolasi: ommaviy bucket kerak emas. */
    String presignedGetUrl(String key, Duration ttl);
}
