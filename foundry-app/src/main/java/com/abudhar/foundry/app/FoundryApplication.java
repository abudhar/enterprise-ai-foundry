package com.abudhar.foundry.app;

import com.abudhar.foundry.core.FoundryOrchestrator;
import com.abudhar.foundry.mcp.FoundryMcpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class FoundryApplication {
    public static void main(String[] args) {
        SpringApplication.run(FoundryApplication.class, args);
    }

    @Bean
    FoundryOrchestrator foundryOrchestrator() {
        return new FoundryOrchestrator();
    }

    @Bean
    FoundryMcpServer foundryMcpServer(FoundryOrchestrator orchestrator, ObjectMapper mapper) {
        return new FoundryMcpServer(orchestrator, mapper);
    }
}
