package com.smarterp.company.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CompanyConfiguration {

    @Bean
    CompanyPolicy companyPolicy() {
        return new CompanyPolicy();
    }
}