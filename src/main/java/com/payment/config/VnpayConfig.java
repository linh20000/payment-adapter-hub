package com.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "vnp")
public class VnpayConfig {
    private String create;
    private String query;
    private String version;
    private String currentcode;
    private String locale;
    private String ordertype;
}
