package com.happycat.cataicodemother.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 多文件代码结构化输出
 */
@Data
@Description("多文件代码结构化输出")
public class MultiFileCodeResult {

    /**
     * html文件内容
     */
    @Description("html文件内容")
    private String htmlCode;

    /**
     * css文件内容
     */
    @Description("css文件内容")
    private String cssCode;

    /**
     * js文件内容
     */
    @Description("js文件内容")
    private String jsCode;

    /**
     * 描述
     */
    @Description("描述")
    private String description;
}
