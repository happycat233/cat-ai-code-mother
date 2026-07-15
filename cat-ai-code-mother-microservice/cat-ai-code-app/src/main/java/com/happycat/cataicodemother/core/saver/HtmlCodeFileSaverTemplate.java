package com.happycat.cataicodemother.core.saver;

import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.ai.model.HtmlCodeResult;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;

/**
 * @author 吴昊
 * @version 1.0
 */
public class HtmlCodeFileSaverTemplate extends CodeFileSaverTemplate<HtmlCodeResult> {

    /**
     * 获取业务类型（子类实现）
     *
     * @return 业务类型
     */
    @Override
    protected CodeGenTypeEnum getBizType() {
        return CodeGenTypeEnum.HTML;
    }

    /**
     * 保存文件（子类实现）
     *
     * @param baseDir 存储路径
     * @param result  生成结果
     */
    @Override
    protected void saveFiles(String baseDir, HtmlCodeResult result) {
        //写入文件
        writeToFile(baseDir, "index.html", result.getHtmlCode());
    }

    /**
     * 验证结果（子类重写）
     *
     * @param result 生成结果
     */
    @Override
    protected void validateResult(HtmlCodeResult result) {
        super.validateResult(result);
        if (StrUtil.isBlank(result.getHtmlCode())) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "HTML 代码为空");
        }
    }
}
