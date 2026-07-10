package com.example.awsragpipeline.config;

import org.springframework.boot.actuate.audit.AuditEventRepository;
import org.springframework.boot.actuate.audit.InMemoryAuditEventRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditConfig {
    @Bean
    public AuditEventRepository auditEventRepository() {
        return new InMemoryAuditEventRepository(); // Replace with a custom DB repo for production
    }
}