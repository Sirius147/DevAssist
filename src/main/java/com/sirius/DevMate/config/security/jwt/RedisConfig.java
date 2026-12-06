package com.sirius.DevMate.config.security.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.net.URI;

@Configuration
public class RedisConfig {

    @Value("${spring.redis.host}")
    private String redisHost;

    @Value("${spring.redis.port}")
    private Integer redisPort;

    @Bean
    public LettuceConnectionFactory lettuceConnectionFactory(
            @Value("${spring.redis.password:}") String password,
            @Value("${spring.redis.ssl:false}") boolean tls,
            @Value("${DEVMATE_REDIS_URL:}") String redisUrl) {
        var server = new RedisStandaloneConfiguration(redisHost, redisPort);
        if (!password.isBlank()) {
            server.setPassword(RedisPassword.of(password));
        }
        if (!redisUrl.isBlank()) {
            URI uri = URI.create(redisUrl);
            if (!("redis".equals(uri.getScheme()) || "rediss".equals(uri.getScheme())) || uri.getHost() == null) {
                throw new IllegalArgumentException("DEVMATE_REDIS_URL must be a redis:// or rediss:// URL");
            }
            server.setHostName(uri.getHost());
            server.setPort(uri.getPort() == -1 ? 6379 : uri.getPort());
            if (uri.getUserInfo() != null) {
                String[] credentials = uri.getUserInfo().split(":", 2);
                if (!credentials[0].isEmpty()) {
                    server.setUsername(credentials[0]);
                }
                if (credentials.length == 2) {
                    server.setPassword(RedisPassword.of(credentials[1]));
                }
            }
            tls = "rediss".equals(uri.getScheme());
        }
        var client = LettuceClientConfiguration.builder();
        if (tls) {
            client.useSsl();
        }
        return new LettuceConnectionFactory(server, client.build());
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(LettuceConnectionFactory cf) {
        var template = new StringRedisTemplate();
        template.setConnectionFactory(cf);
        // 기본 직렬화는 String. JWT 해시/키 저장에 충분함
        return template;

    }
}