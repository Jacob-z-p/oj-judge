package com.ojjudge.common.sandbox;

/**
 * 单条用例在沙箱中的执行状态。对外 JSON 使用枚举常量名。
 *
 * @author jacobzp
 */
public enum CaseExecStatus {
    OK,
    TLE,
    MLE,
    OLE,
    RE;

    /**
     * 按对外编码解析执行状态。无法识别时返回 {@code null}。
     *
     * @param code 状态编码
     * @return 对应枚举，无法识别时为 {@code null}
     */
    public static CaseExecStatus fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (CaseExecStatus status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
