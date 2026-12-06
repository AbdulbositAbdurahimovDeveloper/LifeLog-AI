package org.platform.life_log.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 16:10
 */
public class MockServerSupport implements AutoCloseable {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final MockWebServer server = new MockWebServer();
    private String lastPath;
    private RecordedRequest lastRequest;

    public MockServerSupport() {
        try {
            server.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void enqueueJson(int status, String body) {
        server.enqueue(new MockResponse.Builder()
                .code(status)
                .addHeader("Content-Type", "application/json")
                .body(body)
                .build());
    }

    /** Keyingi so'rovni oladi va tanasini JSON sifatida qaytaradi (tana bo'sh bo'lsa MissingNode). */
    public JsonNode takeJson() {
        try {
            RecordedRequest request = server.takeRequest();
            lastRequest = request;
            lastPath = request.getUrl().encodedPath();
            var body = request.getBody();
            return MAPPER.readTree(body == null ? "" : body.utf8());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public String lastPath() {
        return lastPath;
    }

    public String lastQuery() {
        return lastRequest.getUrl().encodedQuery();
    }

    public String lastHeader(String name) {
        return lastRequest.getHeaders().get(name);
    }

    public String url() {
        return server.url("/").toString().replaceAll("/$", "");
    }

    @Override
    public void close() {
        server.close();
    }
}
