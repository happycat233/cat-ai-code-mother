package com.happycat.cataicodemother.core;

import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @author 吴昊
 * @version 1.0
 */
@SpringBootTest
class AiCodeGeneratorFacadeTest {
    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Test
    void generateAndSaveCode() {
        File file = aiCodeGeneratorFacade.generateAndSaveCode("生成一个用户个人主页，小于50行", CodeGenTypeEnum.HTML);
        Assertions.assertNotNull(file);
    }

    @Test
    void generateAndSaveCodeStream() {
        Flux<String> codeStream= aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个用户个人主页，小于50行", CodeGenTypeEnum.HTML);
        List<String> block = codeStream.collectList().block();
        Assertions.assertNotNull(block);
        Assertions.assertNotNull(codeStream);
        System.out.println(block.toString());
    }
}