package com.happycat.cataicodemother.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * @author 吴昊
 * @version 1.0
 */
public interface ProjectDownloadService {

    /**
     * 下载项目为zip文件
     * @param projectPath 项目路径
     * @param downloadName 下载文件名
     * @param response 响应
     */
    public void downloadProjectAsZip(String projectPath, String downloadName, HttpServletResponse response);
}
