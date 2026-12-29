package com.ojjudge.api.dto;

/**
 * 启用或禁用用户。
 *
 * @author jacobzp
 */
public class UpdateUserStatusRequest {

    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
