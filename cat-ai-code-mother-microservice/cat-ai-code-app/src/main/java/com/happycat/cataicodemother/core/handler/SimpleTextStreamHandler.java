package com.happycat.cataicodemother.core.handler;

import com.happycat.cataicodemother.ai.utils.io.ProjectCodeCache;
import com.happycat.cataicodemother.model.entity.User;
import com.happycat.cataicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.happycat.cataicodemother.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 简单文本流处理器
 * 处理 HTML 和 MULTI_FILE 类型的流式响应
 */
@Slf4j
@Component
public class SimpleTextStreamHandler extends BaseStreamHandler{

    @Resource
    private ProjectCodeCache projectCodeCache;

    /**
     * 处理传统流（HTML, MULTI_FILE）
     * 直接收集完整的文本响应
     *
     * @param originFlux         原始流
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    @Override
    public Flux<String> handle(Flux<String> originFlux,
                               ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        StringBuilder aiResponseBuilder = new StringBuilder();
        return originFlux
                .doOnNext(aiResponseBuilder::append)
                .doOnComplete(() -> {
                    // 流式响应完成后，添加AI消息到对话历史
                    String aiResponse = aiResponseBuilder.toString();
                    chatHistoryService.saveChatHistory(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    // 新代码已落盘，失效缓存，下轮重新从磁盘读取最新版本
                    projectCodeCache.invalidate(appId);
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.saveChatHistory(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    // 磁盘状态不确定，失效缓存避免下轮读到过期代码
                    projectCodeCache.invalidate(appId);
                });
    }
}
