package com.ojjudge.api.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    void submissionIdSerializesAsString() throws Exception {
        String json =
                mapper.writeValueAsString(
                        new SubmissionCreateResponse(2137876963605037058L, "PENDING"));
        assertTrue(json.contains("\"submissionId\":\"2137876963605037058\""), json);
    }

    @Test
    void publicDetailOmitsNullControlledFields() throws Exception {
        SubmissionDetailResponse detail = new SubmissionDetailResponse();
        detail.setId(3001L);
        detail.setAccess("PUBLIC");
        String json = mapper.writeValueAsString(detail);
        assertTrue(json.contains("\"access\":\"PUBLIC\""), json);
        assertFalse(json.contains("\"code\""), json);
        assertFalse(json.contains("judgeInfo"), json);
    }
}
