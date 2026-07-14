package com.happycat.cataicodemother.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.exception.ThrowUtils;
import com.happycat.cataicodemother.manage.CosManager;
import com.happycat.cataicodemother.service.ScreenShotService;
import com.happycat.cataicodemother.utils.screenshot.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * @author 吴昊
 * @version 1.0
 */
@Service
@Slf4j
public class ScreenShotServiceImpl implements ScreenShotService {
    @Resource
    private CosManager cosManager;

    @Resource
    private WebScreenshotUtils webScreenshotUtils;

    /**
     * 生成并上传网页截图
     *
     * @param webUrl 网页地址
     * @return cos存储地址
     */
    @Override
    public String generateAndUploadScreenshot(String webUrl) {
        //校验参数
        ThrowUtils.throwIf(StrUtil.isBlank(webUrl), ErrorCode.PARAMS_ERROR, "网页地址不能为空");
        //生成截图
        String localScreenShotPath = webScreenshotUtils.saveWebPageScreenshot(webUrl);
        ThrowUtils.throwIf(StrUtil.isBlank(localScreenShotPath), ErrorCode.OPERATION_ERROR, "生成截图失败");
        try {
            //上传截图
            String cosUrl = uploadScreenShotToCos(localScreenShotPath);
            ThrowUtils.throwIf(StrUtil.isBlank(cosUrl), ErrorCode.OPERATION_ERROR, "上传截图失败");
            return cosUrl;
        } finally {
            //清理本地存储
            clearLocalScreenShot(localScreenShotPath);
        }
    }

    /**
     * @param localScreenShotPath 本地截图路径
     */
    private void clearLocalScreenShot(String localScreenShotPath) {
        ThrowUtils.throwIf(StrUtil.isBlank(localScreenShotPath), ErrorCode.PARAMS_ERROR, "截图路径不能为空");
        File localScreenShotFile = new File(localScreenShotPath);
        if (localScreenShotFile.exists()) {
            FileUtil.del(localScreenShotFile.getParentFile());
            log.info("清理本地截图文件: {}", localScreenShotPath);
        }
    }

    /**
     * 上传本地文件到cos存储
     *
     * @param localScreenShotPath 本地截图路径
     * @return cos存储地址
     */
    private String uploadScreenShotToCos(String localScreenShotPath) {
        if (StrUtil.isBlank(localScreenShotPath)) {
            return null;
        }
        File localScreenShotFile = new File(localScreenShotPath);
        if (!localScreenShotFile.exists()) {
            return null;
        }
        String fileName = RandomUtil.randomString(8) + "_compress.jpg";
        String cosKey = generateScreenshotKey(fileName);
        return cosManager.uploadFile(cosKey, localScreenShotFile);
    }

    /**
     * 生成截图的对象存储键
     * 格式：/screenshots/2025/07/31/filename.jpg
     */
    private String generateScreenshotKey(String fileName) {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return String.format("/screenshots/%s/%s", datePath, fileName);
    }

}




