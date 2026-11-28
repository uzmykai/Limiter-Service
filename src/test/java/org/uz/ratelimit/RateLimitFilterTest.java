package org.uz.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "limiter.default.max-requests=8",
        "limiter.default.window-seconds=60"
})
@AutoConfigureMockMvc
class RateLimitFilterTest {
    private static final String API = "/api/v1/uz/";
    private static final String CLIENT_IP = "192.0.2.1";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void enforcesConfiguredPoliciesPerPeerAtTheHttpBoundary() throws Exception {
        int ruleId = create("rule", """
                {"name":"Custom","description":"Client limit","status":"active",
                 "max_request":1,"max_seconds_per_request":60}
                """);
        int clientId = create("client", """
                {"ipAddress":"192.0.2.1","status":"active"}
                """);
        assertNotEquals(ruleId, clientId);
        create("client-rule", """
                {"clientId":%d,"ruleId":%d,"status":"active"}
                """.formatted(clientId, ruleId));
        create("rule", """
                {"name":"Default","description":"General limit","status":"active","category":"DEFAULT",
                 "max_request":2,"max_seconds_per_request":60}
                """);

        requestFrom(CLIENT_IP, 200);
        mvc.perform(get(API + "rule/all").header("X-Forwarded-For", "192.0.2.99")
                        .with(request -> { request.setRemoteAddr(CLIENT_IP); return request; }))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, matchesPattern("[1-9][0-9]*")))
                .andExpect(jsonPath("$.code").value("429"));

        requestFrom("192.0.2.2", 200);
        requestFrom("192.0.2.2", 200);
        requestFrom("192.0.2.2", 429);
        requestFrom("192.0.2.3", 200);
    }

    private int create(String resource, String body) throws Exception {
        String response = mvc.perform(post(API + resource).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("data").path("id").asInt();
    }

    private void requestFrom(String ip, int expectedStatus) throws Exception {
        mvc.perform(get(API + "rule/all").with(request -> { request.setRemoteAddr(ip); return request; }))
                .andExpect(status().is(expectedStatus));
    }
}
