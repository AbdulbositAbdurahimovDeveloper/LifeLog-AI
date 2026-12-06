package org.platform.life_log.payload.records;

import org.platform.life_log.entity.Attachment;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
public record StoredPhoto(Attachment attachment, byte[] bytes) {
}
