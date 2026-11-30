package com.seb.eventpass.orders.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;

@Configuration
public class SqsConfig {
    @Bean
    public SqsAsyncClient sqsAsyncClient(@Value("${aws.region:us-east-1}") String region) {
        return SqsAsyncClient.builder()
                .region(Region.of(region))
                .build();
    }
}
