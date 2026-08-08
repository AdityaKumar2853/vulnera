package com.vulnera.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class VulneraBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(VulneraBackendApplication.class, args);
    }
}
