package org.platform.life_log.service.storage;

import org.platform.life_log.service.storage.contract.AttachmentStorage;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
public class UnconfiguredAttachmentStorage implements AttachmentStorage {

    private static final String NOT_CONFIGURED = "storage.not_configured";

    @Override
    public void put(String key, byte[] bytes, String mimeType) {
        throw new IllegalStateException(NOT_CONFIGURED);
    }

    @Override
    public byte[] get(String key) {
        throw new IllegalStateException(NOT_CONFIGURED);
    }
}
