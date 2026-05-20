package com.happycat.cataicodemother.ai;

import com.happycat.cataicodemother.ai.model.HtmlCodeResult;
import com.happycat.cataicodemother.ai.model.MultiFileCodeResult;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import reactor.core.publisher.Flux;

/**
 * AI代码生成服务
 * @author 吴昊
 * @version 1.0
 */
public interface AiCodeGeneratorService {
    /**
     * 生成HTML代码
     * @param userMessage 用户提示词
     * @return HTML代码
     */
    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    HtmlCodeResult generateHtmlCode(String userMessage);

    /**
     * 生成多文件代码
     * @param userMessage 用户提示词
     * @return 多文件代码代码
     */
    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    MultiFileCodeResult generateMultiFileCode(String userMessage);

    /**
     * 生成HTML代码(流式)
     * @param userMessage 用户提示词
     * @return HTML代码
     */
    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    Flux<String> generateHtmlCodeStream(String userMessage);

    /**
     * 生成多文件代码(流式)
     * @param userMessage 用户提示词
     * @return 多文件代码代码
     */
    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    Flux<String> generateMultiFileCodeStream(String userMessage);

    /**
     * 压缩代码(流式）
     * @param chatHistory 聊天记录
     * @return 压缩后的代码
     */
    @SystemMessage(fromResource = "prompt/conversation-memory-compress-system-prompt.txt")
    Flux<String> generateCompressCode(String chatHistory);

    /**
     * 生成 Vue 项目代码（流式）
     *
     * @param userMessage 用户消息
     * @return 生成过程的流式响应
     */
    @SystemMessage(fromResource = "prompt/codegen-vue-project-system-prompt.txt")
    TokenStream generateVueProjectCodeStream(@MemoryId long appId, @UserMessage String userMessage);

}

