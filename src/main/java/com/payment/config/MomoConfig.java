package com.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.context.annotation.Configuration;


import org.springframework.boot.context.properties.ConfigurationProperties;

@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "momo")
public class MomoConfig {

    private String create;
    private String query;
    private String refund;
    private String base;

}