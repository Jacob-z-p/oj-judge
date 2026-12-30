package com.ojjudge.worker.judge;

/**
 * 判题输出规范化：统一换行、去掉行末空白、去掉末尾空行。不使用 {@code strip()} 或 {@code trim()}。
 *
 * @author jacobzp
 */
public final class OutputNormalizer {

    private OutputNormalizer() {}

    /**
     * 规范化程序输出或期望输出。
     *
     * @param text 原始文本，{@code null} 视为空串
     * @return 规范化结果
     */
    public static String normalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String unified = text.replace("\r\n", "\n");
        String[] lines = unified.split("\n", -1);
        StringBuilder builder = new StringBuilder(unified.length());
        int lastContent = -1;
        for (int i = 0; i < lines.length; i++) {
            String stripped = stripTrailingBlank(lines[i]);
            lines[i] = stripped;
            if (!stripped.isEmpty()) {
                lastContent = i;
            }
        }
        if (lastContent < 0) {
            return "";
        }
        for (int i = 0; i <= lastContent; i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(lines[i]);
        }
        return builder.toString();
    }

    private static String stripTrailingBlank(String line) {
        int end = line.length();
        while (end > 0) {
            char ch = line.charAt(end - 1);
            if (ch != ' ' && ch != '\t') {
                break;
            }
            end--;
        }
        return end == line.length() ? line : line.substring(0, end);
    }
}
