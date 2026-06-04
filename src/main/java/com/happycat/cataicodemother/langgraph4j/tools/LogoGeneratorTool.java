package com.happycat.cataicodemother.langgraph4j.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesis;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesisParam;
import com.alibaba.dashscope.aigc.imagesynthesis.ImageSynthesisResult;
import com.happycat.cataicodemother.langgraph4j.model.ImageResource;
import com.happycat.cataicodemother.langgraph4j.model.enums.ImageCategoryEnum;
import com.happycat.cataicodemother.manage.CosManager;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class LogoGeneratorTool {

    @Value("${dashscope.api-key:}")
    private String dashScopeApiKey;

    @Value("${dashscope.image-model:wan2.2-t2i-flash}")
    private String imageModel;

    @Resource
    private CosManager cosManager;

    @Tool("根据描述生成 Logo 设计图片，用于网站品牌标识")
    public List<ImageResource> generateLogos(@P("Logo 设计描述，如名称、行业、风格等，尽量详细") String description) {
        List<ImageResource> logoList = new ArrayList<>();
        try {
            // 构建 Logo 设计提示词
            String logoPrompt = String.format("生成 Logo，Logo 中禁止包含任何文字！Logo 介绍：%s", description);
            ImageSynthesisParam param = ImageSynthesisParam.builder()
                    .apiKey(dashScopeApiKey)
                    .model(imageModel)
                    .prompt(logoPrompt)
                    .size("512*512")
                    .n(1) // 生成 1 张足够，因为 AI 不知道哪张最好
                    .build();
            ImageSynthesis imageSynthesis = new ImageSynthesis();
            ImageSynthesisResult result = imageSynthesis.call(param);
            if (result != null && result.getOutput() != null && result.getOutput().getResults() != null) {
                List<Map<String, String>> results = result.getOutput().getResults();
                for (Map<String, String> imageResult : results) {
                    String imageUrl = imageResult.get("url");
                    // 上传到 COS
                    imageUrl = uploadToCOS(imageUrl);
                    log.info("上传图片到 COS 成功: {}", imageUrl);
                    if (StrUtil.isNotBlank(imageUrl)) {
                        logoList.add(ImageResource.builder()
                                .category(ImageCategoryEnum.LOGO)
                                .description(description)
                                .url(imageUrl)
                                .build());
                    }
                }
            }
        } catch (Exception e) {
            log.error("生成 Logo 失败: {}", e.getMessage(), e);
        }
        return logoList;
    }

    /**
     * 上传图片到 COS
     * @param imageUrl 图片 URL
     * @return cos URL
     */
    private String uploadToCOS(String imageUrl) {
        try {
            File tempOutputFile = FileUtil.createTempFile("logo_output_" + UUID.randomUUID() + "_", ".png", true);
            HttpUtil.downloadFile(imageUrl, tempOutputFile);
            String keyName = String.format("/logo/%s/%s",
                    RandomUtil.randomString(5), tempOutputFile.getName());
            String cosUrl = cosManager.uploadFile(keyName, tempOutputFile);
            // 清理临时文件
            FileUtil.del(tempOutputFile);
            if (StrUtil.isNotBlank(cosUrl)) {
                return cosUrl;
            }
        } catch (IORuntimeException e) {
            log.error("上传图片到 COS 失败: {}", e.getMessage(), e);
        }
        return null;
    }
}
