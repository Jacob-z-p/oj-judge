package com.ojjudge.common.enums;

/**
 * 判题语言。对外 JSON 与入库均使用小写常量名 {@code cpp} / {@code java} / {@code python} / {@code go}。
 *
 * @author jacobzp
 */
public enum JudgeLanguage {
    cpp,
    java,
    python,
    go;

    /**
     * 按对外编码解析语言。大小写必须完全匹配，无法识别时返回 {@code null}。
     *
     * @param code 语言编码
     * @return 对应枚举，无法识别时为 {@code null}
     */
    public static JudgeLanguage fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (JudgeLanguage language : values()) {
            if (language.name().equals(code)) {
                return language;
            }
        }
        return null;
    }

    /** 对外与入库使用的语言编码，与 {@link #name()} 相同。 */
    public String getCode() {
        return name();
    }
}
