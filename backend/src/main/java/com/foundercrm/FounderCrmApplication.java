package com.foundercrm;

import com.foundercrm.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class FounderCrmApplication {

    public static void main(String[] args) {
        SpringApplication.run(FounderCrmApplication.class, args);
    }
}
