package com.happycat.cataicodemother.config;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author 吴昊
 * @version 1.0
 */
@Configuration
@Slf4j
@ConfigurationProperties("langchain4j.open-ai.chat-model")
@Data
public class ReasoningStreamChatModelConfig {

    private String baseUrl;
    private String apiKey;

    /**
     * 配置推理流式模型
     *
     * @return 推理流式模型
     */
    @Bean
    public StreamingChatModel reasoningStreamChatMode() {
        //开发环境
//        final String modelName = "deepseek-chat";
//        final int maxTokens = 8192;

        //生产环境
        final String modelName = "deepseek-reasoner";
        final int maxTokens = 32768;


        return OpenAiStreamingChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .maxTokens(maxTokens)
                .logRequests(true)
                .logResponses(true)
                .build();
    }

}
