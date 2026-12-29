package com.ojjudge.api.controller;

/** Payload of {@code GET /api/ping}. */
public record PingResponse(String service, String profile, String time) {}
