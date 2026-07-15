package com.happycat.cataicodemother.core;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.ai.model.HtmlCodeResult;
import com.happycat.cataicodemother.ai.model.MultiFileCodeResult;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * 代码文件保存器
 *
 * @author 吴昊
 * @version 1.0
 */
@Deprecated
public class CodeFileSaver {
    /**
     * 代码文件保存根路径
     */
    public static final String FILE_SAVE_ROOT_PATH = System.getProperty("user.dir") + "/tmp/code_output";

    /**
     * 保存 HtmlCodeResult
     */
    public static File saveHtmlCodeResult(HtmlCodeResult htmlCodeResult) {
        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.HTML.getValue());
        saveFile(baseDirPath, "index.html", htmlCodeResult.getHtmlCode());
        return new File(baseDirPath);
    }

    /**
     * 保存 MultiFileCodeResult
     */
    public static File saveMultiFileCodeResult(MultiFileCodeResult result) {
        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.MULTI_FILE.getValue());
        saveFile(baseDirPath, "index.html", result.getHtmlCode());
        saveFile(baseDirPath, "style.css", result.getCssCode());
        saveFile(baseDirPath, "script.js", result.getJsCode());
        return new File(baseDirPath);
    }

    /**
     * 构建唯一存储路径 tmp/code_output/bizType_雪花Id
     *
     * @param bizType 文件
     * @return 唯一路径
     */
    private static String buildUniqueDir(String bizType) {
        String uniqueDir = StrUtil.format("{}_{}", bizType, IdUtil.getSnowflakeNextIdStr());
        String dirPath = FILE_SAVE_ROOT_PATH + File.separator + uniqueDir;
        FileUtil.mkdir(dirPath);
        return dirPath;
    }

    /**
     * 保存文件
     *
     * @param dirPath     目录路径
     * @param fileName    文件名
     * @param fileContent 文件内容
     */
    private static void saveFile(String dirPath, String fileName, String fileContent) {
        String filePath = dirPath + File.separator + fileName;
        FileUtil.writeString(fileContent, filePath, StandardCharsets.UTF_8);
    }
}

