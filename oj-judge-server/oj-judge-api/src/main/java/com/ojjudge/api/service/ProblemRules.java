package com.ojjudge.api.service;

import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 题目字段取值与分页参数校验。
 *
 * @author jacobzp
 */
final class ProblemRules {

    static final int DEFAULT_PAGE = 1;
    static final int DEFAULT_PAGE_SIZE = 20;
    static final int MAX_PAGE_SIZE = 50;
    static final int DEFAULT_TIME_LIMIT_MS = 1000;
    static final int DEFAULT_MEMORY_LIMIT_KB = 262144;
    static final int ACCEPT_RATE_P1 = 0;
    static final List<String> DEFAULT_LANGUAGES = List.of("cpp", "java", "python", "go");

    private static final Set<String> DIFFICULTIES = Set.of("easy", "medium", "hard");
    private static final Set<String> STATUSES = Set.of("draft", "published", "archived");
    private static final Set<String> LANGUAGES = Set.of("cpp", "java", "python", "go");

    private ProblemRules() {}

    /**
     * 校验page
     * @param page page
     * @return 校验好的page值
     */
    static int normalizePage(Integer page) {
        int value = page == null ? DEFAULT_PAGE : page; // 如果page为null则默认为DEFAULT_PAGE
        if (value < 1) { // 前端给的信息有问题则抛异常
            throw new BizException(ErrorCode.BAD_REQUEST, "page 必须从 1 开始");
        }
        return value;
    }

    /**
     * 校验pageSize
     * @param pageSize pageSize
     * @return 校验好的pageSize值
     */
    static int normalizePageSize(Integer pageSize) {
        int value = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize; // 如果pageSize为null则默认为DEFAULT_PAGE_SIZE
        if (value < 1 || value > MAX_PAGE_SIZE) { // 前端给的信息有问题则抛异常
            throw new BizException(ErrorCode.BAD_REQUEST, "pageSize 必须在 1 到 50 之间");
        }
        return value;
    }

    /**
     * 校验difficulty
     * @param difficulty 难度
     * @return 校验好的difficulty值
     */
    static String requireDifficulty(String difficulty) {
        String value = trimToNull(difficulty);
        if (value == null || !DIFFICULTIES.contains(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "difficulty 必须是 easy、medium 或 hard");
        }
        return value;
    }

    /**
     * 校验difficulty
     * @param difficulty 难度
     * @return 校验好的difficulty值
     */
    static String optionalDifficulty(String difficulty) {
        String value = trimToNull(difficulty);
        if (value == null) {
            return null;
        }
        return requireDifficulty(value);
    }

    /**
     * 校验status
     * @param status 状态
     * @return 校验好的status值
     */
    static String optionalStatus(String status) {
        String value = trimToNull(status);
        if (value == null) {
            return null;
        }
        if (!STATUSES.contains(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "status 必须是 draft、published 或 archived");
        }
        return value;
    }

    static List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String tag : tags) {
            String value = trimToNull(tag);
            if (value == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "标签不能为空");
            }
            if (value.length() > 32) {
                throw new BizException(ErrorCode.BAD_REQUEST, "单个标签长度不能超过 32");
            }
            unique.add(value);
        }
        return List.copyOf(unique);
    }

    static List<String> normalizeLanguages(List<String> languages, boolean useDefaultWhenMissing) {
        if (languages == null) {
            if (useDefaultWhenMissing) {
                return DEFAULT_LANGUAGES;
            }
            throw new BizException(ErrorCode.BAD_REQUEST, "languages 不能为空");
        }
        if (languages.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "languages 不能为空");
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String language : languages) {
            String value = trimToNull(language);
            if (value == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "languages 含有空值");
            }
            String normalized = value.toLowerCase(Locale.ROOT);
            if (!LANGUAGES.contains(normalized)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "languages 仅支持 cpp、java、python、go");
            }
            unique.add(normalized);
        }
        return List.copyOf(unique);
    }

    static String normalizeSlug(String slug) {
        String value = trimToNull(slug);
        if (value == null) {
            return null;
        }
        if (value.length() > 128) {
            throw new BizException(ErrorCode.BAD_REQUEST, "slug 长度不能超过 128");
        }
        return value;
    }

    static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static List<String> copyOrEmpty(List<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
