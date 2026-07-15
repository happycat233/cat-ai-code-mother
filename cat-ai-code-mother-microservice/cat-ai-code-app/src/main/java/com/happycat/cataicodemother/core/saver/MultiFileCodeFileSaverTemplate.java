package com.happycat.cataicodemother.core.saver;

import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.ai.model.MultiFileCodeResult;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;

/**
 * 多文件代码保存器
 *
 * @author <a href="https://github.com/happycat233">happycat233</a>
 */
public class MultiFileCodeFileSaverTemplate extends CodeFileSaverTemplate<MultiFileCodeResult> {

    @Override
    protected CodeGenTypeEnum getBizType() {
        return CodeGenTypeEnum.MULTI_FILE;
    }

    @Override
    protected void saveFiles(String baseDir,MultiFileCodeResult result) {
        // 保存 HTML 文件
        writeToFile(baseDir, "index.html", result.getHtmlCode());
        // 保存 CSS 文件
        writeToFile(baseDir, "style.css", result.getCssCode());
        // 保存 JavaScript 文件
        writeToFile(baseDir, "script.js", result.getJsCode());
    }

    @Override
    protected void validateResult(MultiFileCodeResult result) {
        super.validateResult(result);
        // 至少要有 HTML 代码，CSS 和 JS 可以为空
        if (StrUtil.isBlank(result.getHtmlCode())) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "HTML代码内容不能为空");
        }
    }
}
