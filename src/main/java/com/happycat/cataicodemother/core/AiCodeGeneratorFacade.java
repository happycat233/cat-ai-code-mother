package com.happycat.cataicodemother.core;

import com.happycat.cataicodemother.ai.AiCodeGeneratorService;
import com.happycat.cataicodemother.ai.AiCodeGeneratorServiceFactory;
import com.happycat.cataicodemother.core.parser.CodeParserExecutor;
import com.happycat.cataicodemother.core.saver.CodeFileSaverExecutor;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;

/**
 * AI生成门面类，组合 生成和保存 功能
 *
 * @author 吴昊
 * @version 1.0
 */
@Slf4j
@Service
public class AiCodeGeneratorFacade {
    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    /**
     * 根据用户输入生成代码并保存到本地
     *
     * @param userMessage     用户输入
     * @param codeGenTypeEnum 生成类型
     * @return 生成的文件
     */
    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "未选择生成类型");
        }
        //根据appId获取aiCodeGeneratorService
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId,codeGenTypeEnum);
        Object codeResult = switch (codeGenTypeEnum) {
            case HTML -> aiCodeGeneratorService.generateHtmlCode(userMessage);
            case MULTI_FILE -> aiCodeGeneratorService.generateMultiFileCode(userMessage);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR,
                    "不支持的生成类型：" + codeGenTypeEnum.getValue());
        };
        return CodeFileSaverExecutor.executeSaver(codeResult, codeGenTypeEnum, appId);
    }

    /**
     * 根据用户输入生成代码并保存到本地(流式)
     *
     * @param userMessage     用户输入
     * @param codeGenTypeEnum 生成类型
     * @return 生成的文件
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "未选择生成类型");
        }
        //根据appId获取aiCodeGeneratorService
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenTypeEnum);
        Flux<String> rawStream = switch (codeGenTypeEnum) {
            case HTML -> aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
            case MULTI_FILE -> aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
            case VUE_PROJECT -> aiCodeGeneratorService.generateVueProjectCodeStream(appId,userMessage);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR,
                    "不支持的生成类型：" + codeGenTypeEnum.getValue());
        };
        return processCodeStream(rawStream, codeGenTypeEnum, appId);
    }

    private Flux<String> processCodeStream(Flux<String> result, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        StringBuilder codeBuilder = new StringBuilder();
        // 动态拼接代码
        return result.doOnNext(codeBuilder::append).doOnComplete(() -> {
            try {
                String completeResult = codeBuilder.toString();
                Object parserResult = CodeParserExecutor.executeParser(completeResult, codeGenTypeEnum);
                // 保存到本地
                File file = CodeFileSaverExecutor.executeSaver(parserResult, codeGenTypeEnum, appId);
                log.info("保存成功：{}", file.getPath());
            } catch (Exception e) {
                log.error("保存 {} 类型代码失败", codeGenTypeEnum.getValue(), e);
            }
        });
    }

}
