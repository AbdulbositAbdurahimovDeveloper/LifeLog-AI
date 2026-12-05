package org.platform.life_log.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.platform.life_log.service.telegram.dispatcher.UpdateSink;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.telegram.telegrambots.meta.api.objects.Update;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:10
 */
@AutoConfigureMockMvc
class WebhookControllerTest extends AbstractIntegrationTest {

    private static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UpdateSink sink;

    @Test
    void wrongSecret_returns401_andNothingDispatched() throws Exception {
        mvc.perform(webhook("{\"update_id\":9001}").header(SECRET_HEADER, "wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(webhook("{\"update_id\":9001}"))
                .andExpect(status().isUnauthorized());

        verify(sink, after(300).never()).handle(any());
    }

    @Test
    void validUpdate_returns200_andSinkCalledOnce() throws Exception {
        mvc.perform(authorized("{\"update_id\":9002,\"message\":{\"message_id\":1,\"date\":1,\"chat\":{\"id\":100,\"type\":\"private\"},\"from\":{\"id\":100,\"is_bot\":false,\"first_name\":\"A\"}}}"))
                .andExpect(status().isOk());

        verify(sink, timeout(2000).times(1)).handle(any());
    }

    @Test
    void albumUpdate_isParsedIntoLibraryUpdate() throws Exception {
        String body = """
                {"update_id":9003,"unknown_field":1,"message":{"message_id":5,"media_group_id":"g1",
                "from":{"id":100,"is_bot":false,"first_name":"A"},"chat":{"id":100,"type":"private"},
                "photo":[{"file_id":"a","file_unique_id":"a","width":90,"height":90},
                {"file_id":"b","file_unique_id":"b","width":800,"height":800}],"future_field":{"x":1}}}
                """;
        mvc.perform(authorized(body)).andExpect(status().isOk());

        ArgumentCaptor<Update> captor = ArgumentCaptor.forClass(Update.class);
        verify(sink, timeout(2000)).handle(captor.capture());
        Update update = captor.getValue();
        assertThat(update.getMessage().getMediaGroupId()).isEqualTo("g1");
        assertThat(update.getMessage().getPhoto()).hasSize(2);
        assertThat(update.getMessage().getFrom().getId()).isEqualTo(100L);
    }

    @Test
    void sameUpdateIdTwice_sinkCalledOnce() throws Exception {
        String body = "{\"update_id\":9004,\"message\":{\"message_id\":1,\"date\":1,\"chat\":{\"id\":100,\"type\":\"private\"},\"from\":{\"id\":100,\"is_bot\":false,\"first_name\":\"A\"}}}";
        mvc.perform(authorized(body)).andExpect(status().isOk());
        mvc.perform(authorized(body)).andExpect(status().isOk());

        verify(sink, timeout(2000).times(1)).handle(any());
        verify(sink, after(300).times(1)).handle(any());
    }

    @Test
    void malformedBody_returns400() throws Exception {
        mvc.perform(authorized("not json")).andExpect(status().isBadRequest());

        verify(sink, never()).handle(any());
    }

    @Test
    void otherPaths_areRejected() throws Exception {
        mvc.perform(get("/")).andExpect(status().is4xxClientError());
    }

    private MockHttpServletRequestBuilder webhook(String body) {
        return post("/telegram/webhook").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder authorized(String body) {
        return webhook(body).header(SECRET_HEADER, "test-secret");
    }
}
