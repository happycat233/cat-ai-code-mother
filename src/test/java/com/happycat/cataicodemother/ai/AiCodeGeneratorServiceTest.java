package com.happycat.cataicodemother.ai;

import com.happycat.cataicodemother.ai.model.HtmlCodeResult;
import com.happycat.cataicodemother.ai.model.MultiFileCodeResult;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author 吴昊
 * @version 1.0
 */
@SpringBootTest
class AiCodeGeneratorServiceTest {
    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;


    @Test
    void generateHtmlCode() {
        HtmlCodeResult code = aiCodeGeneratorService.generateHtmlCode("给我生成一个博客网站前端页面,不超过20行");
        Assertions.assertNotNull(code);
    }

    @Test
    void generateMultiFileCode() {
        MultiFileCodeResult code = aiCodeGeneratorService.generateMultiFileCode("给我生成一个记事本网站前端页面，不超过20行");
        Assertions.assertNotNull(code);
    }
}