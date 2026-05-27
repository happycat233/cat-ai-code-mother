package com.happycat.cataicodemother.utils;

import cn.hutool.core.img.ImgUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.config.ScreenshotProperties;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.utils.screenshot.WebDriverPool;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;
import java.util.UUID;

/**
 * 网页截图工具：从 {@link WebDriverPool} 借出独占 driver 完成截图，用完归还
 *
 * @author 吴昊
 */
@Slf4j
@Component
public class WebScreenshotUtils {

    @Resource
    private WebDriverPool webDriverPool;

    @Resource
    private ScreenshotProperties properties;

    /**
     * 保存网页截图
     *
     * @param webUrl 网页地址
     * @return 压缩后的截图本地路径；失败返回 null
     */
    public String saveWebPageScreenshot(String webUrl) {
        if (StrUtil.isBlank(webUrl)) {
            log.error("网页截图失败: webUrl 为空");
            return null;
        }
        WebDriver driver = null;
        boolean driverBroken = false;
        try {
            driver = webDriverPool.borrow();
            String imageRootDir = System.getProperty("user.dir") + File.separator
                    + "tmp" + File.separator + "screenshots" + File.separator
                    + UUID.randomUUID().toString().substring(0, 8);
            FileUtil.mkdir(imageRootDir);
            final String imageSuffix = ".png";
            String imagePath = imageRootDir + File.separator + RandomUtil.randomString(5) + imageSuffix;
            driver.get(webUrl);
            waitForPageLoad(driver);
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            saveImage(screenshot, imagePath);
            final String compressSuffix = "_compress.jpg";
            String compressImagePath = imageRootDir + File.separator + RandomUtil.randomString(5) + compressSuffix;
            compressImage(imagePath, compressImagePath);
            FileUtil.del(imagePath);
            log.info("保存成功{}", compressImagePath);
            return compressImagePath;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // 视为 driver 已损坏，避免坏 driver 回到池中
            driverBroken = true;
            log.error("网页截图失败: {}", webUrl, e);
            return null;
        } finally {
            if (driver != null) {
                if (driverBroken) {
                    webDriverPool.invalidate(driver);
                } else {
                    webDriverPool.returnDriver(driver);
                }
            }
        }
    }

    private static void saveImage(byte[] image, String savePath) {
        try {
            FileUtil.writeBytes(image, savePath);
        } catch (Exception e) {
            log.error("保存截图失败: {}", savePath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "保存截图失败");
        }
    }

    private static void compressImage(String originalPath, String compressPath) {
        final float compressQuality = 0.5f;
        try {
            ImgUtil.compress(FileUtil.file(originalPath), FileUtil.file(compressPath), compressQuality);
        } catch (Exception e) {
            log.error("压缩图片失败: {}", originalPath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "压缩图片失败");
        }
    }

    private void waitForPageLoad(WebDriver driver) {
        ScreenshotProperties.Driver driverCfg = properties.getDriver();
        try {
            WebDriverWait wait = new WebDriverWait(driver,
                    Duration.ofSeconds(driverCfg.getReadyStateTimeoutSeconds()));
            wait.until(d -> "complete".equals(
                    ((JavascriptExecutor) d).executeScript("return document.readyState")));
            Thread.sleep(driverCfg.getExtraWaitMillis());
            log.info("页面加载完成");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("等待页面加载被中断");
        } catch (Exception e) {
            log.error("等待页面加载时出现异常，继续执行截图", e);
        }
    }
}
