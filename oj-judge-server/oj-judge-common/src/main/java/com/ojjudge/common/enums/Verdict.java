package com.ojjudge.common.enums;

/**
 * 判题结论。对外 JSON 与入库均使用枚举常量名。
 *
 * @author jacobzp
 */
public enum Verdict {
    AC,
    WA,
    TLE,
    MLE,
    RE,
    CE,
    OLE,
    SE;

    /**
     * 按对外编码解析结论。无法识别时返回 {@code null}。
     *
     * @param code 结论编码
     * @return 对应枚举，无法识别时为 {@code null}
     */
    public static Verdict fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (Verdict verdict : values()) {
            if (verdict.name().equals(code)) {
                return verdict;
            }
        }
        return null;
    }
}
