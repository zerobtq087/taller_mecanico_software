package com.taller.security;

import com.taller.security.config.InitialAdminProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableConfigurationProperties(InitialAdminProperties.class)
@EnableCaching
public class TallerSecurityApplication {
    public static void main(String[] args) {
        SpringApplication.run(TallerSecurityApplication.class, args);
    }
}
