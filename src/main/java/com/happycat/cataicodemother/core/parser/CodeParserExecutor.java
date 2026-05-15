package com.happycat.cataicodemother.core.parser;

import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;

/**
 * 代码解析器执行器
 * @author 吴昊
 * @version 1.0
 */
public class CodeParserExecutor {

    private static final HtmlCodeParser htmlCodeParser = new HtmlCodeParser();
    private static final MultiFileCodeParser multiFileCodeParser = new MultiFileCodeParser();
    private static final CompressedCodeParser compressedCodeParser = new CompressedCodeParser();

    /**
     * 执行代码解析
     *
     * @param code ai生成代码
     * @param codeGenTypeEnum 生成类型
     * @return 解析结果
     */
    public static Object executeParser(String code, CodeGenTypeEnum codeGenTypeEnum) {
        return switch (codeGenTypeEnum) {
            case HTML -> htmlCodeParser.parseCode(code);
            case MULTI_FILE -> multiFileCodeParser.parseCode(code);
            case COMPRESS -> compressedCodeParser.parseCode(code);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的生成类型：" + codeGenTypeEnum.getValue());
        };
    }
}
