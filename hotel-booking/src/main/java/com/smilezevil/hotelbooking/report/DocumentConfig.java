package com.smilezevil.hotelbooking.report;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(DocumentProperties.class)
public class DocumentConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}