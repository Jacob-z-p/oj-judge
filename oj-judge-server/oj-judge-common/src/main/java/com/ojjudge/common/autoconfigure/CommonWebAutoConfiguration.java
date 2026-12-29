package com.ojjudge.common.autoconfigure;

import com.ojjudge.common.web.GlobalExceptionHandler;
import com.ojjudge.common.web.TraceIdFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.DispatcherServlet;

/**
 * 注册公共 Web Bean，使 api / worker / sandbox 无需扫描 {@code com.ojjudge.common} 即可装配。
 *
 * <p>{@link TraceIdFilter} 仅通过 {@link FilterRegistrationBean} 注册，避免再作为普通 {@code Filter} Bean 被重复注册。
 *
 * @author jacobzp
 */
@AutoConfiguration // 自动加载类的候选名单
@ConditionalOnWebApplication(
        type = ConditionalOnWebApplication.Type.SERVLET) // 条件注解:确认这是 Servlet Web 应用
@ConditionalOnClass(DispatcherServlet.class) // 条件注解:确认类路径上有 Spring MVC
public class CommonWebAutoConfiguration {

    @Bean // 告诉spring这个方法的返回值要放进容器,成为一个Bean
    @ConditionalOnMissingBean(
            name =
                    "traceIdFilterRegistration") // 条件注解:只有容器里还没有名为traceIdFilterRegistration的Bean时,这个方法才会执行
    public FilterRegistrationBean<TraceIdFilter> traceIdFilterRegistration() {
        // 创建过滤器TraceIdFilter, 把过滤器交给注册器FilterRegistrationBean
        FilterRegistrationBean<TraceIdFilter> registration =
                new FilterRegistrationBean<>(new TraceIdFilter());
        // 设置过滤器名字(servlet容器)
        registration.setName("traceIdFilter");
        // 设置执行顺序:最高优先级
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean // 告诉spring这个方法的返回值要放进容器,成为一个Bean
    @ConditionalOnMissingBean // 条件注解:只有容器里还没有这个类型的Bean时,这个方法才会执行
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }
}
