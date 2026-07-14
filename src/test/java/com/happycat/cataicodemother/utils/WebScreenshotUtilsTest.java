package com.happycat.cataicodemother.utils;

import com.happycat.cataicodemother.utils.screenshot.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author 吴昊
 * @version 1.0
 */
@Slf4j
@SpringBootTest
public class WebScreenshotUtilsTest {

    @Resource
    private WebScreenshotUtils webScreenshotUtils;

    @Test
    void saveWebPageScreenshot() {
        String testUrl = "https://www.baidu.com";
        String webPageScreenshot = webScreenshotUtils.saveWebPageScreenshot(testUrl);
        Assertions.assertNotNull(webPageScreenshot);
    }
}
