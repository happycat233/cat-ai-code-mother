package com.happycat.cataicodemother.core.parser;

import com.happycat.cataicodemother.ai.model.CompressedCodeResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 对话记忆压缩结果解析器（先 user、后 ai 两个 fenced 代码块）
 *
 * @author <a href="https://github.com/happycat233">happycat233</a>
 */
public class CompressedCodeParser implements CodeParser<CompressedCodeResult> {

    private static final Pattern USER_BLOCK_PATTERN =
            Pattern.compile("```user\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern AI_BLOCK_PATTERN =
            Pattern.compile("```ai\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    @Override
    public CompressedCodeResult parseCode(String codeContent) {
        CompressedCodeResult result = new CompressedCodeResult();
        String userSummary = extractCodeByPattern(codeContent, USER_BLOCK_PATTERN);
        String aiSummary = extractCodeByPattern(codeContent, AI_BLOCK_PATTERN);
        if (userSummary != null && !userSummary.trim().isEmpty()) {
            result.setUserSummary(userSummary.trim());
        }
        if (aiSummary != null && !aiSummary.trim().isEmpty()) {
            result.setAiSummary(aiSummary.trim());
        }
        return result;
    }

    private String extractCodeByPattern(String content, Pattern pattern) {
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
