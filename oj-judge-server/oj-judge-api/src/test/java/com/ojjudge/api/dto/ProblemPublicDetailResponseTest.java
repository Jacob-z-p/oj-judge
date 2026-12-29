package com.ojjudge.api.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * 公开详情响应类型不得包含参考说明、状态、创建人和用例全量字段。
 *
 * @author jacobzp
 */
class ProblemPublicDetailResponseTest {

    @Test
    void publicDetailTypeExcludesHiddenFields() {
        Set<String> names =
                Arrays.stream(ProblemPublicDetailResponse.class.getRecordComponents())
                        .map(RecordComponent::getName)
                        .collect(Collectors.toSet());
        assertTrue(names.contains("samples"));
        assertTrue(names.contains("statementMd"));
        assertFalse(names.contains("answerMd"));
        assertFalse(names.contains("status"));
        assertFalse(names.contains("createdBy"));
        assertFalse(names.contains("cases"));
    }
}
