package com.ojjudge.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Propagates {@code X-Trace-Id}. Generates a 32-char UUID (no hyphens) when the inbound header is
 * absent. Writes MDC key {@code traceId} and echoes the header on the response.
 */
public class TraceIdFilter extends OncePerRequestFilter {

  public static final String HEADER_NAME = "X-Trace-Id";
  public static final String MDC_KEY = "traceId";

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String traceId = resolveTraceId(request.getHeader(HEADER_NAME));
    MDC.put(MDC_KEY, traceId);
    response.setHeader(HEADER_NAME, traceId);
    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove(MDC_KEY);
    }
  }

  static String resolveTraceId(String inbound) {
    if (inbound == null || inbound.isBlank()) {
      return UUID.randomUUID().toString().replace("-", "");
    }
    return inbound.trim();
  }
}
