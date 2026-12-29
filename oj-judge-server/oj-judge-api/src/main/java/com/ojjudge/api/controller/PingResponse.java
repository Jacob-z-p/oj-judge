package com.ojjudge.api.controller;

/**
 * {@code GET /api/ping} 的响应载荷。
 *
 * @author jacobzp
 */
public record PingResponse(String service, String profile, String time) {}
