package com.floatchat.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** HTTP client for the Python AI microservice, with explicit connect/read timeouts. */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient aiServiceClient(@Value("${app.ai-service.base-url}") String baseUrl,
                                      @Value("${app.ai-service.timeout-seconds}") int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(timeoutSeconds * 1_000);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
