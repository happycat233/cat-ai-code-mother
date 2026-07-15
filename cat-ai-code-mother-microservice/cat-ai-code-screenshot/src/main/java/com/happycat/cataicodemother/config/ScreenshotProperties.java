package com.happycat.cataicodemother.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 截图服务配置：WebDriver 池 + Chrome 启动参数
 *
 * @author 吴昊
 */
@Data
@Component
@ConfigurationProperties(prefix = "screenshot")
public class ScreenshotProperties {

    private Pool pool = new Pool();

    private Driver driver = new Driver();

    @Data
    public static class Pool {
        /**
         * 池中最大对象数。每个 ChromeDriver 约占 200~500MB 内存，需按机器配置评估
         */
        private int maxTotal = 2;

        /**
         * 最少空闲对象数。0 表示完全懒加载，第一次借用才启动 Chrome，
         * 避免应用启动时因 Chrome 初始化失败导致整体启动失败
         */
        private int minIdle = 0;

        private int maxIdle = 2;

        /**
         * 借用对象时的最大等待时间（毫秒），超时抛业务异常由上层处理
         */
        private long maxWaitMillis = 120_000L;

        private boolean testOnBorrow = true;

        private boolean testOnReturn = false;

        private boolean testWhileIdle = true;

        private long timeBetweenEvictionRunsMillis = 60_000L;

        private long minEvictableIdleTimeMillis = 300_000L;
    }

    @Data
    public static class Driver {
        private int windowWidth = 1600;

        private int windowHeight = 900;

        private int pageLoadTimeoutSeconds = 30;

        private int implicitWaitSeconds = 10;

        /**
         * 页面加载完成后的额外等待时间（毫秒），用于等待动态内容渲染
         */
        private long extraWaitMillis = 2000L;

        private int readyStateTimeoutSeconds = 10;
    }
}
