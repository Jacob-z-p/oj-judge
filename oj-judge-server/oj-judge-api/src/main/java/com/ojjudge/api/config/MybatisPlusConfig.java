package com.ojjudge.api.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置。显式注册 {@link MybatisPlusInterceptor} 并加入分页内部插件，避免 Starter 在已存在该 Bean 时不再自动合并
 * {@link PaginationInnerInterceptor}。Mapper 扫描放在本配置类，完整启动时生效，Web 切片测试不会加载。
 *
 * @author jacobzp
 */
@Configuration
@MapperScan("com.ojjudge.api.mapper")
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
