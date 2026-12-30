package com.ojjudge.api.dto;

/**
 * 创建提交的请求体。{@code problemId} 用字符串接收，同时兼容数字形式的 JSON 输入。
 *
 * @author jacobzp
 */
public class SubmissionCreateRequest {

    private String problemId;
    private String language;
    private String code;

    public String getProblemId() {
        return problemId;
    }

    public void setProblemId(String problemId) {
        this.problemId = problemId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
