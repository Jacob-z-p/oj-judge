package com.ojjudge.sandbox.config;

import com.ojjudge.sandbox.security.InternalTokenFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * 注册内部鉴权过滤器，顺序位于 TraceId 过滤器之后。
 *
 * @author jacobzp
 */
@Configuration
public class SandboxWebConfig {

    @Bean
    public InternalTokenFilter internalTokenFilter(SandboxInternalProperties internalProperties) {
        return new InternalTokenFilter(internalProperties);
    }

    @Bean
    public FilterRegistrationBean<InternalTokenFilter> internalTokenFilterRegistration(
            InternalTokenFilter filter) {
        FilterRegistrationBean<InternalTokenFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setName("internalTokenFilter");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        registration.addUrlPatterns("/internal/*");
        return registration;
    }
}
