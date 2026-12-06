package com.sirius.DevMate.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(name = "devmate.rag.generation-enabled", havingValue = "true")
public class RagModelConfig {
    @Bean
    OpenAiApi ragOpenAiApi(@Value("${OPENAI_API_KEY}") String apiKey) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(20));
        return OpenAiApi.builder().apiKey(apiKey)
                .restClientBuilder(RestClient.builder().requestFactory(requests)).build();
    }

    @Bean
    ChatModel projectChatModel(OpenAiApi api, @Value("${devmate.rag.model:gpt-4o-mini}") String model) {
        return OpenAiChatModel.builder().openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder().model(model).maxTokens(450).build())
                .retryTemplate(RetryTemplate.builder().maxAttempts(1).build())
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "devmate.rag.vector-enabled", havingValue = "true")
    EmbeddingModel projectEmbeddingModel(OpenAiApi api) {
        return new OpenAiEmbeddingModel(api, MetadataMode.NONE,
                OpenAiEmbeddingOptions.builder().model("text-embedding-3-small").build(),
                RetryTemplate.builder().maxAttempts(1).build());
    }
}
