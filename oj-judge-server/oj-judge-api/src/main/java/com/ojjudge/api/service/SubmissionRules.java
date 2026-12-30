package com.ojjudge.api.service;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.enums.SubmissionStatus;
import com.ojjudge.common.enums.Verdict;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.judge.JudgeLimits;
import java.nio.charset.StandardCharsets;

/**
 * 提交请求与查询筛选参数校验。
 *
 * @author jacobzp
 */
final class SubmissionRules {

    static final String ACCESS_PUBLIC = "PUBLIC";
    static final String ACCESS_OWNER = "OWNER";
    static final String ACCESS_ADMIN = "ADMIN";
    static final String ROLE_ADMIN = "admin";
    static final String PROBLEM_PUBLISHED = "published";

    private SubmissionRules() {}

    static int normalizePage(Integer page) {
        return ProblemRules.normalizePage(page);
    }

    static int normalizePageSize(Integer pageSize) {
        return ProblemRules.normalizePageSize(pageSize);
    }

    static long requirePositiveId(String raw, String field) {
        String value = ProblemRules.trimToNull(raw);
        if (value == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, field + " 必须是合法正整数");
        }
        return parsePositiveId(value, field);
    }

    static Long optionalPositiveId(String raw, String field) {
        String value = ProblemRules.trimToNull(raw);
        if (value == null) {
            return null;
        }
        return parsePositiveId(value, field);
    }

    static JudgeLanguage requireLanguage(String language) {
        String value = ProblemRules.trimToNull(language);
        JudgeLanguage parsed = JudgeLanguage.fromCode(value);
        if (parsed == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "language 仅支持 cpp、java、python、go");
        }
        return parsed;
    }

    static String optionalLanguage(String language) {
        String value = ProblemRules.trimToNull(language);
        if (value == null) {
            return null;
        }
        return requireLanguage(value).getCode();
    }

    static String optionalStatus(String status) {
        String value = ProblemRules.trimToNull(status);
        if (value == null) {
            return null;
        }
        if (SubmissionStatus.fromCode(value) == null) {
            throw new BizException(
                    ErrorCode.BAD_REQUEST, "status 必须是 PENDING、JUDGING、FINISHED 或 FAILED");
        }
        return value;
    }

    static String optionalVerdict(String verdict) {
        String value = ProblemRules.trimToNull(verdict);
        if (value == null) {
            return null;
        }
        if (Verdict.fromCode(value) == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "verdict 不是合法的判题结论");
        }
        return value;
    }

    static String requireCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "code 不能为空");
        }
        int bytes = code.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > JudgeLimits.CODE_MAX_BYTES) {
            throw new BizException(ErrorCode.BAD_REQUEST, "code 的 UTF-8 长度不能超过 65536 字节");
        }
        return code;
    }

    static String optionalUsername(String username) {
        return ProblemRules.trimToNull(username);
    }

    static boolean isAdmin(String role) {
        return ROLE_ADMIN.equals(role);
    }

    private static long parsePositiveId(String value, String field) {
        if (!value.chars().allMatch(Character::isDigit)) {
            throw new BizException(ErrorCode.BAD_REQUEST, field + " 必须是合法正整数");
        }
        try {
            long id = Long.parseLong(value);
            if (id <= 0) {
                throw new BizException(ErrorCode.BAD_REQUEST, field + " 必须是合法正整数");
            }
            return id;
        } catch (NumberFormatException ex) {
            throw new BizException(ErrorCode.BAD_REQUEST, field + " 必须是合法正整数");
        }
    }
}
