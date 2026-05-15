package com.happycat.cataicodemother.core;

import com.happycat.cataicodemother.ai.model.CompressedCodeResult;
import com.happycat.cataicodemother.ai.model.HtmlCodeResult;
import com.happycat.cataicodemother.ai.model.MultiFileCodeResult;
import com.happycat.cataicodemother.core.parser.CompressedCodeParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class CodeParserTest {

    @Test
    void parseHtmlCode() {
        String codeContent = """
                随便写一段描述：
                html 格式
                ```html
                <!DOCTYPE html>
                <html>
                <head>
                    <title>测试页面</title>
                </head>
                <body>
                    <h1>Hello World!</h1>
                </body>
                </html>
                ```
                随便写一段描述
                """;
        HtmlCodeResult result = CodeParser.parseHtmlCode(codeContent);
        Assertions.assertNotNull(result);
        Assertions.assertNotNull(result.getHtmlCode());
    }

    @Test
    void parseMultiFileCode() {
        String codeContent = """
                创建一个完整的网页：
                html 格式
                ```html
                <!DOCTYPE html>
                <html>
                <head>
                    <title>多文件示例</title>
                    <link rel="stylesheet" href="style.css">
                </head>
                <body>
                    <h1>欢迎使用</h1>
                    <script src="script.js"></script>
                </body>
                </html>
                ```
                css 格式
                ```css
                h1 {
                    color: blue;
                    text-align: center;
                }
                ```
                ```js
                console.log('页面加载完成');
                ```
                文件创建完成！
                """;
        MultiFileCodeResult result = CodeParser.parseMultiFileCode(codeContent);
        Assertions.assertNotNull(result);
        Assertions.assertNotNull(result.getHtmlCode());
        Assertions.assertNotNull(result.getCssCode());
        Assertions.assertNotNull(result.getJsCode());
    }

    @Test
    void parseCompressedCode() {
        String codeContent = """
                ```user
                用户侧摘要：需要做登录页；技术栈 Vue3。
                ```

                ```ai
                助手侧摘要：已给出组件结构，待接入接口。
                ```
                """;
        CompressedCodeResult result = new CompressedCodeParser().parseCode(codeContent);
        Assertions.assertNotNull(result);
        Assertions.assertEquals("用户侧摘要：需要做登录页；技术栈 Vue3。", result.getUserSummary());
        Assertions.assertEquals("助手侧摘要：已给出组件结构，待接入接口。", result.getAiSummary());
    }
}
