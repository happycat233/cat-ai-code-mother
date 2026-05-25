package com.happycat.cataicodemother.utils;

import cn.hutool.core.img.ImgUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import io.github.bonigarcia.wdm.WebDriverManager;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.time.Duration;
import java.util.UUID;

@Slf4j
public class WebScreenshotUtils {
    //TODO：用消息队列优化
    private static final WebDriver webDriver;

    static {
        final int DEFAULT_WIDTH = 1600;
        final int DEFAULT_HEIGHT = 900;
        webDriver = initChromeDriver(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    @PreDestroy
    public void destroy() {
        webDriver.quit();
    }

    public static String saveWebPageScreenshot(String webUrl) {
        //基础参数校验
        if (StrUtil.isBlank(webUrl)) {
            log.error("网页截图失败: webUrl 为空");
            return null;
        }
        try {
            //创建截图保存目录
            String IMAGE_ROOT_DIR = System.getProperty("user.dir") + File.separator
                    + "tmp" + File.separator + "screenshots" + File.separator + UUID.randomUUID().toString().substring(0, 8);
            FileUtil.mkdir(IMAGE_ROOT_DIR);
            //截图
            final String IMAGE_SUFFIX = ".png";
            String imagePath = IMAGE_ROOT_DIR + File.separator + RandomUtil.randomString(5) + IMAGE_SUFFIX;
            webDriver.get(webUrl);
            //等待响应
            waitForPageLoad(webDriver);
            //获取截图
            byte[] screenshot = ((TakesScreenshot) webDriver).getScreenshotAs(OutputType.BYTES);
            //保存截图
            savaImage(screenshot, imagePath);
            //压缩截图
            final String COMPRESS_SUFFIX = "_compress.jpg";
            String compressImagePath = IMAGE_ROOT_DIR + File.separator + RandomUtil.randomString(5) + COMPRESS_SUFFIX;
            compressImage(imagePath, compressImagePath);
            //删除原本截图
            FileUtil.del(imagePath);
            //返回保存路径
            log.info("保存成功{}", compressImagePath);
            return compressImagePath;
        } catch (Exception e) {
            log.error("网页截图失败: {}", webUrl, e);
            return null;
        }

    }

    /**
     * 初始化 Chrome 浏览器驱动
     */
    private static WebDriver initChromeDriver(int width, int height) {
        try {
            // 自动管理 ChromeDriver
            WebDriverManager.chromedriver().setup();
            // 配置 Chrome 选项
            ChromeOptions options = new ChromeOptions();
            // 无头模式
            options.addArguments("--headless");
            // 禁用GPU（在某些环境下避免问题）
            options.addArguments("--disable-gpu");
            // 禁用沙盒模式（Docker环境需要）
            options.addArguments("--no-sandbox");
            // 禁用开发者shm使用
            options.addArguments("--disable-dev-shm-usage");
            // 设置窗口大小
            options.addArguments(java.lang.String.format("--window-size=%d,%d", width, height));
            // 禁用扩展
            options.addArguments("--disable-extensions");
            // 设置用户代理
            options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
            // 创建驱动
            WebDriver driver = new ChromeDriver(options);
            // 设置页面加载超时
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
            // 设置隐式等待
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            return driver;
        } catch (Exception e) {
            log.error("初始化 Chrome 浏览器失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "初始化 Chrome 浏览器失败");
        }
    }

    /**
     * 保存截图
     *
     * @param image    图片数据
     * @param savaPath 保存路径
     */
    private static void savaImage(byte[] image, String savaPath) {
        try {
            FileUtil.writeBytes(image, savaPath);
        } catch (Exception e) {
            log.error("保存截图失败: {}", savaPath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "保存截图失败");
        }
    }

    private static void compressImage(String originalPath, String compressPath) {
        //压缩质量
        final float COMPRESS_QUALITY = 0.5f;
        try {
            ImgUtil.compress(FileUtil.file(originalPath), FileUtil.file(compressPath), COMPRESS_QUALITY);
        } catch (Exception e) {
            log.error("压缩图片失败: {}", originalPath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "压缩图片失败");
        }
    }

    /**
     * 等待页面加载完成
     */
    private static void waitForPageLoad(WebDriver driver) {
        try {
            // 创建等待页面加载对象
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            // 等待 document.readyState 为complete
            wait.until(webDriver ->
                    ((JavascriptExecutor) webDriver).executeScript("return document.readyState")
                            .equals("complete")
            );
            // 额外等待一段时间，确保动态内容加载完成
            Thread.sleep(2000);
            log.info("页面加载完成");
        } catch (Exception e) {
            log.error("等待页面加载时出现异常，继续执行截图", e);
        }
    }

}
