package com.happycat.cataicodemother.model.dto.app;

import com.happycat.cataicodemother.common.PageRequest;
import com.happycat.cataicodemother.constant.AppConstant;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@EqualsAndHashCode(callSuper = true)
@Data
public class AppQueryRequest extends PageRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用封面
     */
    private String cover;

    /**
     * 应用初始化的 prompt
     */
    private String initPrompt;

    /**
     * 代码生成类型（枚举）
     */
    private String codeGenType;

    /**
     * 部署标识
     */
    private String deployKey;

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 创建用户id
     */
    private Long userId;

    private static final long serialVersionUID = 1L;

    /**
     * 归一化精选应用列表查询参数，保证相同语义请求生成相同缓存 key
     */
    public void normalizeForGoodAppQuery() {
        if (this.getPageNum() <= 0) {
            this.setPageNum(1);
        }
        if (this.getPageSize() <= 0) {
            this.setPageSize(10);
        }
        this.setPriority(AppConstant.GOOD_APP_PRIORITY);
    }
}
