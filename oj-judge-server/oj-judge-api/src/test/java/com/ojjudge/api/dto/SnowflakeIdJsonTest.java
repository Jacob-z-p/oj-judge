package com.ojjudge.api.dto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * 雪花 ID 超出 JavaScript 安全整数，对外 JSON 必须写成字符串。
 *
 * @author jacobzp
 */
class SnowflakeIdJsonTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void problemIdSerializesAsString() throws Exception {
        String json = mapper.writeValueAsString(new ProblemIdResponse(2137876024953491457L));
        assertTrue(json.contains("\"id\":\"2137876024953491457\""), json);
    }

    @Test
    void userProfileIdSerializesAsString() throws Exception {
        UserProfileResponse profile = new UserProfileResponse();
        profile.setId(2137876021975535618L);
        profile.setUsername("alice");
        String json = mapper.writeValueAsString(profile);
        assertTrue(json.contains("\"id\":\"2137876021975535618\""), json);
    }
}
