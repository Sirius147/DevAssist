package com.sirius.DevMate.config.security.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class RedisConfig {

    @Value("${spring.redis.host}")
    private String redisHost;

    @Value("${spring.redis.port}")
    private Integer redisPort;

    @Bean
    public LettuceConnectionFactory lettuceConnectionFactory(
            @Value("${spring.redis.password:}") String password,
            @Value("${spring.redis.ssl:false}") boolean tls) {
        var server = new RedisStandaloneConfiguration(redisHost, redisPort);
        if (!password.isBlank()) {
            server.setPassword(RedisPassword.of(password));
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