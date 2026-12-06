package com.sirius.DevMate.config;

import com.sirius.DevMate.service.rag.ProjectChunking;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagRetrievalConfig {
    @Bean
    ProjectChunking projectChunking(@Value("${devmate.rag.chunk-size:1200}") int size,
                                    @Value("${devmate.rag.chunk-overlap:120}") int overlap) {
        return new ProjectChunking(size, overlap);
    }
}
