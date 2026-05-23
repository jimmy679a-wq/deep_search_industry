package com.deepresearch.backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.deepresearch")
@MapperScan("com.deepresearch.backend.repository")
public class DeepResearchApplication {
    public static void main(String[] args) {
        SpringApplication.run(DeepResearchApplication.class, args);
    }
}
