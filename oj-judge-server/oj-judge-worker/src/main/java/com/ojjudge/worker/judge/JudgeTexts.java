package com.ojjudge.worker.judge;

import com.ojjudge.common.judge.JudgeLimits;
import java.nio.charset.StandardCharsets;

/**
 * Worker 侧文本截断与输出上限计算。common 未提供对应方法，因此在本模块实现。
 *
 * @author jacobzp
 */
public final class JudgeTexts {

    private JudgeTexts() {}

    /**
     * 按 UTF-8 字节数计算单用例输出上限：{@code min(16MB, max(1MB, 2 × 期望输出字节数))}。
     *
     * @param expectedOutput 期望输出，{@code null} 视为空
     * @return 输出上限字节数
     */
    public static int outputLimitFor(String expectedOutput) {
        int expectedBytes =
                expectedOutput == null ? 0 : expectedOutput.getBytes(StandardCharsets.UTF_8).length;
        long doubled = 2L * expectedBytes;
        long atLeastOneMb = Math.max(1024L * 1024L, doubled);
        long capped = Math.min(JudgeLimits.OUTPUT_LIMIT_BYTES_DEFAULT, atLeastOneMb);
        return (int) capped;
    }

    /**
     * 按字符数截断，且不切开 UTF-16 代理对。
     *
     * @param text 原文，可为 {@code null}
     * @param maxChars 最大字符数
     * @return 截断后的文本；原文为 {@code null} 时返回 {@code null}
     */
    public static String truncate(String text, int maxChars) {
        if (text == null) {
            return null;
        }
        if (maxChars <= 0) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        int end = maxChars;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }
}
