package com.happycat.cataicodemother.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * html代码结构化输出
 */
@Data
@Description("html代码结构化输出")
public class HtmlCodeResult {
    /**
     * html代码
     */
    @Description("html代码")
    private String htmlCode;

    /**
     * 描述
     */
    @Description("描述")
    private String description;
}
