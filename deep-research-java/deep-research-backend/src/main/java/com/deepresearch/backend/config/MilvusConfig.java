package com.deepresearch.backend.config;

import io.milvus.client.MilvusClient;
import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class MilvusConfig {

    @Value("${deep-research.milvus.host:localhost}")
    private String host;

    @Value("${deep-research.milvus.port:19530}")
    private int port;

    @Bean
    public MilvusClient milvusClient() {
        try {
            ConnectParam connectParam = ConnectParam.newBuilder()
                    .withHost(host)
                    .withPort(port)
                    .build();
            MilvusClient client = new MilvusServiceClient(connectParam);
            log.info("Milvus connected to {}:{}", host, port);
            return client;
        } catch (Throwable e) {
            log.warn("Milvus not available at {}:{} — vector search disabled. Error: {}", host, port, e.getMessage());
            return null;
        }
    }
}
