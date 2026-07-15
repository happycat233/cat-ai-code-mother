package com.happycat.cataicodemother.utils.screenshot;

import com.happycat.cataicodemother.config.ScreenshotProperties;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.NoSuchElementException;

/**
 * WebDriver 对象池（Spring 管理），解决并发截图错乱与初始化失败永久报废两大问题
 *
 * @author 吴昊
 */
@Slf4j
@Component
public class WebDriverPool {

    @Resource
    private ScreenshotProperties properties;

    private GenericObjectPool<WebDriver> pool;

    @PostConstruct
    public void init() {
        ScreenshotProperties.Pool poolCfg = properties.getPool();
        GenericObjectPoolConfig<WebDriver> config = new GenericObjectPoolConfig<>();
        config.setMaxTotal(poolCfg.getMaxTotal());
        config.setMinIdle(poolCfg.getMinIdle());
        config.setMaxIdle(poolCfg.getMaxIdle());
        config.setMaxWait(Duration.ofMillis(poolCfg.getMaxWaitMillis()));
        config.setTestOnBorrow(poolCfg.isTestOnBorrow());
        config.setTestOnReturn(poolCfg.isTestOnReturn());
        config.setTestWhileIdle(poolCfg.isTestWhileIdle());
        config.setTimeBetweenEvictionRuns(Duration.ofMillis(poolCfg.getTimeBetweenEvictionRunsMillis()));
        config.setMinEvictableIdleDuration(Duration.ofMillis(poolCfg.getMinEvictableIdleTimeMillis()));
        config.setJmxEnabled(false);
        this.pool = new GenericObjectPool<>(new WebDriverPooledObjectFactory(properties), config);
        log.info("WebDriver 池初始化完成: maxTotal={}, minIdle={}, maxWaitMillis={}",
                poolCfg.getMaxTotal(), poolCfg.getMinIdle(), poolCfg.getMaxWaitMillis());
    }

    /**
     * 借出一个 WebDriver；必须配合 {@link #returnDriver} 在 try-finally 中使用
     */
    public WebDriver borrow() {
        try {
            return pool.borrowObject();
        } catch (NoSuchElementException e) {
            log.error("WebDriver 借用超时，池已满且等待 {}ms 后仍无可用对象",
                    properties.getPool().getMaxWaitMillis());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "截图服务繁忙，请稍后重试");
        } catch (Exception e) {
            log.error("WebDriver 借用失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "截图服务暂不可用");
        }
    }

    public void returnDriver(WebDriver driver) {
        if (driver == null) {
            return;
        }
        try {
            pool.returnObject(driver);
        } catch (Exception e) {
            log.warn("WebDriver 归还失败，尝试销毁", e);
            invalidate(driver);
        }
    }

    /**
     * 标记对象无效并销毁，让池在下次借用时重新创建一个健康实例
     */
    public void invalidate(WebDriver driver) {
        if (driver == null) {
            return;
        }
        try {
            pool.invalidateObject(driver);
        } catch (Exception e) {
            log.warn("WebDriver 销毁失败", e);
        }
    }

    @PreDestroy
    public void shutdown() {
        if (pool != null) {
            log.info("应用关闭，开始销毁 WebDriver 池: active={}, idle={}",
                    pool.getNumActive(), pool.getNumIdle());
            pool.close();
            log.info("WebDriver 池已销毁");
        }
    }
}
