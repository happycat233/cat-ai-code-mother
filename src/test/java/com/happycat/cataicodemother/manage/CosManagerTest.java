package com.happycat.cataicodemother.manage;

import cn.hutool.core.util.RandomUtil;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @author 吴昊
 * @version 1.0
 */
@SpringBootTest
class CosManagerTest {
    @Resource
    private CosManager cosManager;
    @Test
    void uploadFile() {
        String fileName = RandomUtil.randomString(8) + "_compress.jpg";
        String cosKey = generateScreenshotKey(fileName);
        File localScreenShotFile = new File("D:\\Program\\PracticalProjects\\cat-ai-code-mother\\tmp\\screenshots\\d7b6f63d\\yhXyc_compress.jpg");
        String s = cosManager.uploadFile(cosKey, localScreenShotFile);
        System.out.println(s);
    }
    private String generateScreenshotKey(String fileName) {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return String.format("/screenshots/%s/%s", datePath, fileName);
    }
}