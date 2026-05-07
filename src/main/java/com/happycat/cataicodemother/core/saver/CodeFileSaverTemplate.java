package com.happycat.cataicodemother.core.saver;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;

import static com.happycat.cataicodemother.constant.AppConstant.CODE_OUTPUT_ROOT_DIR;


/**
 * @author 吴昊
 * @version 1.0
 */
public abstract class CodeFileSaverTemplate<T> {
    /**
     * 代码文件保存根路径
     */
    public static final String FILE_SAVE_ROOT_PATH = CODE_OUTPUT_ROOT_DIR;

    public final File saveCode(T result, Long appId) {
        //校验
        validateResult(result);

        //构建唯一存储路径
        String baseDir = buildUniqueDir(appId);

        //保存
        saveFiles(baseDir, result);

        //返回
        return new File(baseDir);
    }


    /**
     * 构建唯一存储路径 tmp/code_output/bizType_雪花Id
     *
     * @return 唯一路径
     */
    protected final String buildUniqueDir(Long appId) {
        if (appId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId不能为空");
        }
        String bizType = getBizType().getValue();
        String uniqueDir = StrUtil.format("{}_{}", bizType, appId);
        String dirPath = FILE_SAVE_ROOT_PATH + File.separator + uniqueDir;
        FileUtil.mkdir(dirPath);
        return dirPath;
    }

    /**
     * 保存单个文件
     *
     * @param dirPath     目录路径
     * @param fileName    文件名
     * @param fileContent 文件内容
     */
    protected final void writeToFile(String dirPath, String fileName, String fileContent) {
        if (StrUtil.isNotBlank(fileContent)) {
            String filePath = dirPath + File.separator + fileName;
            FileUtil.writeString(fileContent, filePath, StandardCharsets.UTF_8);
        }
    }

    /**
     * 校验生成结果（可以子类实现）
     *
     * @param result 生成结果
     */
    protected void validateResult(T result) {
        if (result == null)
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "生成代码失败");
    }


    /**
     * 获取业务类型（子类实现）
     *
     * @return 业务类型
     */
    protected abstract CodeGenTypeEnum getBizType();


    /**
     * 保存文件（子类实现）
     *
     * @param baseDir 存储路径
     * @param result  生成结果
     */
    protected abstract void saveFiles(String baseDir, T result);
}
