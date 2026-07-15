package com.happycat.cataicodemother.utils.screenshot;

import com.happycat.cataicodemother.config.ScreenshotProperties;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

/**
 * WebDriver 对象池工厂，由 Commons Pool2 回调驱动其生命周期方法。
 *
 * @author 吴昊
 */
@Slf4j
@RequiredArgsConstructor
public class WebDriverPooledObjectFactory extends BasePooledObjectFactory<WebDriver> {

    private final ScreenshotProperties properties;

    @Override
    public WebDriver create() {
        ScreenshotProperties.Driver driverCfg = properties.getDriver();
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments(String.format("--window-size=%d,%d",
                driverCfg.getWindowWidth(), driverCfg.getWindowHeight()));
        options.addArguments("--disable-extensions");
        options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
        ChromeDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(
                Duration.ofSeconds(driverCfg.getPageLoadTimeoutSeconds()));
        driver.manage().timeouts().implicitlyWait(
                Duration.ofSeconds(driverCfg.getImplicitWaitSeconds()));
        log.info("WebDriver 创建成功: {}", driver);
        return driver;
    }

    @Override
    public PooledObject<WebDriver> wrap(WebDriver driver) {
        return new DefaultPooledObject<>(driver);
    }

    @Override
    public boolean validateObject(PooledObject<WebDriver> p) {
        try {
            p.getObject().getCurrentUrl();
            return true;
        } catch (Exception e) {
            log.warn("WebDriver 健康检查失败，将被销毁: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 归还时清理 cookie 并跳转 about:blank，避免下一次借用受上次状态污染
     */
    @Override
    public void passivateObject(PooledObject<WebDriver> p) {
        try {
            WebDriver driver = p.getObject();
            driver.manage().deleteAllCookies();
            driver.get("about:blank");
        } catch (Exception e) {
            log.warn("WebDriver 归还清理失败，标记为不可用: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public void destroyObject(PooledObject<WebDriver> p) {
        try {
            p.getObject().quit();
            log.info("WebDriver 已销毁: {}", p.getObject());
        } catch (Exception e) {
            log.warn("WebDriver 销毁异常: {}", e.getMessage());
        }
    }
}
