package com.happycat.cataicodemother.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 对话压缩等后台任务使用的线程池（避免在 Web 请求线程上 block 流式模型输出）。
 */
@Configuration
@Deprecated
public class ChatCompressExecutorConfig {

    @Bean(name = "chatCompressExecutor")
    public Executor chatCompressExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("chat-compress-");
        executor.initialize();
        return executor;
    }
}
