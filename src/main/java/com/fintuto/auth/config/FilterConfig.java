package com.fintuto.auth.config;

import com.fintuto.auth.filter.JwtValidationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {

    @Bean
    public FilterRegistrationBean<JwtValidationFilter> jwtValidationFilterRegistration(
            JwtValidationFilter jwtValidationFilter) {
        FilterRegistrationBean<JwtValidationFilter> registration = new FilterRegistrationBean<>(jwtValidationFilter);
        registration.setOrder(1);
        registration.addUrlPatterns("/*");
        registration.setName("jwtValidationFilter");
        return registration;
    }
}
