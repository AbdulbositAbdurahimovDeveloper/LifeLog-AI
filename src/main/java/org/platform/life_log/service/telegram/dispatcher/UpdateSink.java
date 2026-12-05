package org.platform.life_log.service.telegram.dispatcher;

import org.telegram.telegrambots.meta.api.objects.Update;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:30
 */
public interface UpdateSink {

    void handle(Update update);
}
