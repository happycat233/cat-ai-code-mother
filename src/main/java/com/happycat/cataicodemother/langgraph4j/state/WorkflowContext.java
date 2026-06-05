package com.happycat.cataicodemother.langgraph4j.state;

import com.happycat.cataicodemother.langgraph4j.model.ImageCollectionPlan;
import com.happycat.cataicodemother.langgraph4j.model.ImageResource;
import com.happycat.cataicodemother.langgraph4j.model.QualityResult;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工作流上下文 - 存储所有状态信息
 * 该类用于管理工作流执行过程中的各种状态和数据，包括当前步骤、提示词、图片资源等。
 * 使用了 Lombok 注解简化代码，实现了序列化接口以支持对象持久化。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowContext implements Serializable {

    /**
     * WorkflowContext 在 MessagesState 中的存储key
     * 用于在消息状态中唯一标识和检索 WorkflowContext 对象
     */
    public static final String WORKFLOW_CONTEXT_KEY = "workflowContext";

    /**
     * 当前执行步骤
     * 记录工作流当前执行到的具体步骤，用于流程控制和状态追踪
     */
    private String currentStep;

    /**
     * 用户原始输入的提示词
     * 保存用户最初输入的提示信息，用于后续处理和参考
     */
    private String originalPrompt;

    /**
     * 图片资源字符串
     * 以字符串形式存储的图片资源列表，可能用于序列化或传输
     */
    private String imageListStr;

    /**
     * 图片资源列表
     */
    private List<ImageResource> imageList;

    /**
     * 增强后的提示词
     */
    private String enhancedPrompt;

    /**
     * 代码生成类型
     */
    private CodeGenTypeEnum generationType;

    /**
     * 生成的代码目录
     */
    private String generatedCodeDir;

    /**
     * 图片收集计划
     */
    private ImageCollectionPlan imageCollectionPlan;


    /**
     * 并发图片收集的中间结果字段
     */
    private List<ImageResource> contentImages;
    private List<ImageResource> illustrations;
    private List<ImageResource> diagrams;
    private List<ImageResource> logos;

    /**
     * 构建成功的目录
     */
    private String buildResultDir;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 质量检查结果
     */
    private QualityResult qualityResult;

    @Serial
    private static final long serialVersionUID = 1L;

    // ========== 上下文操作方法 ==========

    /**
     * 从 MessagesState 中获取 WorkflowContext
     */
    public static WorkflowContext getContext(MessagesState<String> state) {
        return (WorkflowContext) state.data().get(WORKFLOW_CONTEXT_KEY);
    }

    /**
     * 将 WorkflowContext 保存到 MessagesState 中
     */
    public static Map<String, Object> saveContext(WorkflowContext context) {
        return Map.of(WORKFLOW_CONTEXT_KEY, context);
    }
}
