package com.ojjudge.common.enums;

/**
 * 提交流程状态。对外 JSON 与入库均使用枚举常量名。
 *
 * @author jacobzp
 */
public enum SubmissionStatus {
    PENDING,
    JUDGING,
    FINISHED,
    FAILED;

    /**
     * 按对外编码解析状态。无法识别时返回 {@code null}。
     *
     * @param code 状态编码
     * @return 对应枚举，无法识别时为 {@code null}
     */
    public static SubmissionStatus fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (SubmissionStatus status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /** 是否为终态。 */
    public boolean isTerminal() {
        return this == FINISHED || this == FAILED;
    }
}
