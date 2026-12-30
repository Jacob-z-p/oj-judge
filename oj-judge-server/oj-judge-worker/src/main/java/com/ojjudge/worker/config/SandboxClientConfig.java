package com.ojjudge.worker.config;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 构造带连接超时和读超时的沙箱 {@link RestClient}。
 *
 * @author jacobzp
 */
@Configuration
public class SandboxClientConfig {

    /**
     * 按文档使用 JDK 请求工厂：连接 3 秒、读取 200 秒。
     *
     * @param builder Boot 自动配置的 RestClient 构建器
     * @param sandboxProperties 超时与根地址
     * @return 指向沙箱的客户端
     */
    @Bean
    RestClient sandboxRestClient(RestClient.Builder builder, SandboxProperties sandboxProperties) {
        ClientHttpRequestFactory factory =
                ClientHttpRequestFactoryBuilder.jdk()
                        .build(
                                HttpClientSettings.defaults()
                                        .withTimeouts(
                                                sandboxProperties.getConnectTimeout(),
                                                sandboxProperties.getReadTimeout()));
        return builder.baseUrl(sandboxProperties.getBaseUrl()).requestFactory(factory).build();
    }
}
