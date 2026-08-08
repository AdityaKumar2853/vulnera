package com.vulnera.backend.config;

import com.vulnera.scanner.ScannerEngine;
import com.vulnera.scanner.impl.JavaParserScannerEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ScannerConfig {

    @Bean
    public ScannerEngine scannerEngine() {
        return new JavaParserScannerEngine();
    }
}
