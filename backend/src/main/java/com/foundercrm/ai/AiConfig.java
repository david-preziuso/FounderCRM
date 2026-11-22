package com.foundercrm.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foundercrm.config.AppProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class AiConfig {

    @Bean
    HttpClient foundercrmHttpClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.ai.provider", havingValue = "openai")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText('${app.ai.openai-api-key:}')")
    SalesAi openAiSalesAi(AppProperties properties, ObjectMapper objectMapper, HttpClient foundercrmHttpClient) {
        return new OpenAiSalesAi(properties, objectMapper, foundercrmHttpClient);
    }

    @Bean
    @ConditionalOnMissingBean(SalesAi.class)
    SalesAi mockSalesAi() {
        return new MockSalesAi();
    }
}
