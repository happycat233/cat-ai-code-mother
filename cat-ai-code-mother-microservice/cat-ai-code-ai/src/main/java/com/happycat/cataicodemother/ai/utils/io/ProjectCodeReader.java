package com.happycat.cataicodemother.ai.utils.io;

import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.constant.AppConstant;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 项目代码读取工具类（静态、无状态）
 * <p>
 * 统一封装"按 appId + 代码生成类型" 解析磁盘项目根目录、读取单个文件、
 * 按系统 prompt 的代码块格式拼接全量代码的能力。
 * <p>
 * 路径规则与 {@link com.happycat.cataicodemother.core.saver.CodeFileSaverTemplate#buildUniqueDir}
 * 保持一致：{@code tmp/code_output/{bizType}_{appId}/...}。
 *
 * @author 吴昊
 * @version 1.0
 */
@Slf4j
public final class ProjectCodeReader {

    private ProjectCodeReader() {
    }

    /**
     * 解析项目根目录：{@code tmp/code_output/{bizType.value}_{appId}}
     *
     * @param appId 应用 ID
     * @param type  代码生成类型
     * @return 项目根目录 Path；参数非法返回 null
     */
    public static Path resolveRootDir(Long appId, CodeGenTypeEnum type) {
        if (appId == null || type == null) {
            return null;
        }
        String projectDirName = type.getValue() + "_" + appId;
        return Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
    }

    /**
     * 读取项目下的单个文件。
     * <p>
     * 文件失败一律返回 null，由调用方决定如何兜底（不抛异常，避免影响主流程）。
     *
     * @param relativeFilePath 相对路径（绝对路径将原样使用，不再走 appId 拼接）
     * @param appId            应用 ID
     * @param type             代码生成类型
     * @return 文件内容；不存在 / 非常规文件 / 读取异常时返回 null
     */
    public static String readOne(String relativeFilePath, Long appId, CodeGenTypeEnum type) {
        if (StrUtil.isBlank(relativeFilePath)) {
            return null;
        }
        try {
            Path path = Paths.get(relativeFilePath);
            if (!path.isAbsolute()) {
                Path root = resolveRootDir(appId, type);
                if (root == null) {
                    return null;
                }
                path = root.resolve(relativeFilePath);
                log.info("读取：{}", path);
            }
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                return null;
            }
            return Files.readString(path);
        } catch (IOException e) {
            log.warn("ProjectCodeReader.readOne failed: path={}, appId={}, type={}, err={}",
                    relativeFilePath, appId, type, e.getMessage());
            return null;
        }
    }

    /**
     * 读取项目下的全量代码，并按系统 prompt 的 fenced code block 格式拼接，便于直接注入到对话上下文。
     * <ul>
     *   <li>HTML：1 个 {@code ```html```} 块（index.html）</li>
     *   <li>MULTI_FILE：依次 html / css / javascript 三块（index.html / style.css / script.js）</li>
     *   <li>其它类型（含 VUE_PROJECT、COMPRESS）：直接返回 null</li>
     * </ul>
     * 缺失的文件不会输出空代码块（Q3 决策）。
     *
     * @param appId 应用 ID
     * @param type  代码生成类型
     * @return 拼接后的代码字符串；目录不存在、无任何核心文件、不支持的类型均返回 null
     */
    public static String readAllFormatted(Long appId, CodeGenTypeEnum type) {
        if (type == null) {
            return null;
        }
        Path root = resolveRootDir(appId, type);
        if (root == null || !Files.exists(root) || !Files.isDirectory(root)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        switch (type) {
            case HTML -> {
                String html = readOne("index.html", appId, type);
                if (StrUtil.isNotBlank(html)) {
                    appendCodeBlock(sb, "html", html);
                }
            }
            case MULTI_FILE -> {
                String html = readOne("index.html", appId, type);
                String css = readOne("style.css", appId, type);
                String js = readOne("script.js", appId, type);
                if (StrUtil.isNotBlank(html)) {
                    appendCodeBlock(sb, "html", html);
                }
                if (StrUtil.isNotBlank(css)) {
                    appendCodeBlock(sb, "css", css);
                }
                if (StrUtil.isNotBlank(js)) {
                    appendCodeBlock(sb, "javascript", js);
                }
            }
            default -> {
                return null;
            }
        }
        String content = sb.toString();
        return StrUtil.isBlank(content) ? null : content;
    }

    private static void appendCodeBlock(StringBuilder sb, String lang, String code) {
        sb.append("```").append(lang).append('\n')
                .append(code);
        if (!code.endsWith("\n")) {
            sb.append('\n');
        }
        sb.append("```\n\n");
    }
}
