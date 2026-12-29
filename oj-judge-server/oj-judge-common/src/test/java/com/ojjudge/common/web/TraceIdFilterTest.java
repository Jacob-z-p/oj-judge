package com.ojjudge.common.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * {@link TraceIdFilter} 的单元测试：校验生成、透传与清理 TraceId。
 *
 * @author jacobzp
 */
class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void generatesAndPropagatesTraceId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain =
                (req, res) -> {
                    String traceId = MDC.get(TraceIdFilter.MDC_KEY);
                    assertNotNull(traceId);
                    assertEquals(32, traceId.length());
                    assertFalse(traceId.contains("-"));
                    assertEquals(
                            traceId,
                            ((MockHttpServletResponse) res).getHeader(TraceIdFilter.HEADER_NAME));
                };

        filter.doFilter(request, response, chain);

        String header = response.getHeader(TraceIdFilter.HEADER_NAME);
        assertNotNull(header);
        assertEquals(32, header.length());
        assertNull(MDC.get(TraceIdFilter.MDC_KEY));
    }

    @Test
    void reusesInboundTraceIdHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TraceIdFilter.HEADER_NAME, " inbound-trace ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain =
                (req, res) -> assertEquals("inbound-trace", MDC.get(TraceIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        assertEquals("inbound-trace", response.getHeader(TraceIdFilter.HEADER_NAME));
        assertTrue(TraceIdFilter.resolveTraceId("abc").equals("abc"));
    }
}
