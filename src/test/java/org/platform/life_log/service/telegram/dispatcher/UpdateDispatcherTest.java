package org.platform.life_log.service.telegram.dispatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:20
 */
class UpdateDispatcherTest {

    @SuppressWarnings("unchecked")
    private final UpdateDispatcher dispatcher = new UpdateDispatcher(mock(ObjectProvider.class));

    @Test
    void tasksOfSameUser_runInSubmissionOrder() throws Exception {
        List<Integer> order = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch done = new CountDownLatch(50);

        IntStream.range(0, 50).forEach(i -> dispatcher.submitForUser(100L, () -> {
            order.add(i);
            done.countDown();
        }));

        assertThat(done.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(order).containsExactlyElementsOf(IntStream.range(0, 50).boxed().toList());
        dispatcher.shutdown();
    }
}
