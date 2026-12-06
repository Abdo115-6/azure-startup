package com.smarterp.company.mapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CompanyMapperConfiguration {

    @Bean
    CompanyMapper companyMapper() {
        return new CompanyMapper();
    }
}