package com.happycat.cataicodemother.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 对话记忆压缩结构化输出（对应先 user、后 ai 两个 fenced 代码块）
 */
@Data
@Description("对话记忆压缩结构化输出")
public class CompressedCodeResult {

    /**
     * 精炼后的用户历史对话摘要（多轮 user 内容合并）
     */
    @Description("精炼后的用户历史对话摘要")
    private String userSummary;

    /**
     * 精炼后的助手历史对话摘要（多轮 ai 内容合并）
     */
    @Description("精炼后的助手历史对话摘要")
    private String aiSummary;
}
