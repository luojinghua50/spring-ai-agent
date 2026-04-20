package com.agent.infrastructure.vectorstore.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Milvus 配置
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "vector.store.type", havingValue = "milvus", matchIfMissing = true)
public class MilvusConfig {

    @Value("${milvus.host:localhost}")
    private String host;

    @Value("${milvus.port:19530}")
    private int port;

    @Value("${milvus.username:}")
    private String username;

    @Value("${milvus.password:}")
    private String password;

    @Value("${milvus.database:default}")
    private String database;

    @Bean
    public MilvusServiceClient milvusClient() {
        log.info("初始化 Milvus 客户端: {}:{}", host, port);

        ConnectParam.Builder builder = ConnectParam.newBuilder()
                .withHost(host)
                .withPort(port)
                .withDatabaseName(database);

        // 如果配置了用户名和密码
        if (username != null && !username.isEmpty()) {
            builder.withAuthorization(username, password);
        }

        MilvusServiceClient client = new MilvusServiceClient(builder.build());
        log.info("Milvus 客户端初始化成功");

        return client;
    }
}
