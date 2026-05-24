package com.happycat.cataicodemother.service.impl;

import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.ai.AiCodeGeneratorService;
import com.happycat.cataicodemother.ai.AiCodeGeneratorServiceFactory;
import com.happycat.cataicodemother.ai.model.CompressedCodeResult;
import com.happycat.cataicodemother.constant.UserConstant;
import com.happycat.cataicodemother.core.parser.CodeParserExecutor;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.exception.ThrowUtils;
import com.happycat.cataicodemother.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.happycat.cataicodemother.model.entity.App;
import com.happycat.cataicodemother.model.entity.User;
import com.happycat.cataicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import com.happycat.cataicodemother.service.AppService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.happycat.cataicodemother.model.entity.ChatHistory;
import com.happycat.cataicodemother.mapper.ChatHistoryMapper;
import com.happycat.cataicodemother.service.ChatHistoryService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * 对话历史 服务层实现。
 *
 * @author <a href="https://github.com/happycat233">程序员happycat</a>
 */
@Service
@Slf4j
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements ChatHistoryService {

    @Resource
    @Lazy
    private AppService appService;

    @Resource
    @Lazy
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    @Qualifier("chatCompressExecutor")
    private Executor chatCompressExecutor;

    //压缩历史记录临界点
    public static final int THRESHOLD_OF_COMPRESS = 10;
    //每次压缩多少条
    public static final int COMPRESS_SIZE = 10;

    @Override
    public boolean saveChatHistory(Long appId, String message, String messageType, Long userId) {
        //验证参数合法性
        ThrowUtils.throwIf(appId == null || appId < 0, ErrorCode.PARAMS_ERROR, "appId不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "chatMessage不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(messageType), ErrorCode.PARAMS_ERROR, "chatType不能为空");
        ThrowUtils.throwIf(userId == null || userId < 0, ErrorCode.PARAMS_ERROR, "userId不能为空");
        //验证枚举类型正确
        ChatHistoryMessageTypeEnum messageTypeEnum = ChatHistoryMessageTypeEnum.getEnumByValue(messageType);
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "chatType参数不合法");
        //存入数据库
        ChatHistory chatHistory = ChatHistory.builder()
                .appId(appId)
                .message(message)
                .messageType(messageType)
                .userId(userId)
                .build();
        boolean saved = false;
        try {
            saved = this.save(chatHistory);
        } catch (Exception e) {
            log.error("保存聊天历史记录失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "保存聊天历史记录失败");
        }
        return saved;
    }

    @Override
    public boolean saveCompressedChatHistory(Long appId, String message, String messageType, Long userId, LocalDateTime createTime) {
        //验证参数合法性
        ThrowUtils.throwIf(appId == null || appId < 0, ErrorCode.PARAMS_ERROR, "appId不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "chatMessage不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(messageType), ErrorCode.PARAMS_ERROR, "chatType不能为空");
        ThrowUtils.throwIf(userId == null || userId < 0, ErrorCode.PARAMS_ERROR, "userId不能为空");
        ThrowUtils.throwIf(createTime == null, ErrorCode.PARAMS_ERROR, "createTime不能为空");
        //验证枚举类型正确
        ChatHistoryMessageTypeEnum messageTypeEnum = ChatHistoryMessageTypeEnum.getEnumByValue(messageType);
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "chatType参数不合法");
        //存入数据库
        ChatHistory chatHistory = ChatHistory.builder()
                .appId(appId)
                .message(message)
                .messageType(messageType)
                .createTime(createTime)
                .userId(userId)
                .build();
        return this.save(chatHistory);
    }
    /**
     * 根据应用ID按创建时间游标分页查询聊天历史记录
     *
     * @param appId          应用ID
     * @param pageSize       每页大小
     * @param lastCreateTime 上一条查询最早时间
     * @param loginUser      登录用户
     * @return 返回一个分页对象，包含查询到的聊天历史记录
     */
    @Override
    public Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
                                                      LocalDateTime lastCreateTime,
                                                      User loginUser) {
        //请求参数基础校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(pageSize <= 0 || pageSize > 50, ErrorCode.PARAMS_ERROR, "页面大小必须在1-50之间");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        // 验证权限：只有应用创建者和管理员可以查看
        App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        boolean isAdmin = UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
        boolean isCreator = app.getUserId().equals(loginUser.getId());
        ThrowUtils.throwIf(!isAdmin && !isCreator, ErrorCode.NO_AUTH_ERROR, "无权查看该应用的对话历史");
        // 构建查询条件
        ChatHistoryQueryRequest queryRequest = new ChatHistoryQueryRequest();
        queryRequest.setAppId(appId);
        queryRequest.setLastCreateTime(lastCreateTime);
        QueryWrapper queryWrapper = this.getQueryWrapper(queryRequest);
        // 查询数据
        return this.page(Page.of(1, pageSize), queryWrapper);
    }

    /**
     * 根据应用ID删除对话历史记录
     *
     * @param appId 应用ID
     * @return 操作是否成功
     */
    @Override
    public boolean deleteByAppId(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("appId", appId);
        return this.remove(queryWrapper);
    }

    /**
     * 获取查询包装类
     *
     * @param chatHistoryQueryRequest 查询对话历史请求
     * @return QueryWrapper
     */
    @Override
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (chatHistoryQueryRequest == null) {
            return queryWrapper;
        }
        Long id = chatHistoryQueryRequest.getId();
        String message = chatHistoryQueryRequest.getMessage();
        String messageType = chatHistoryQueryRequest.getMessageType();
        Long appId = chatHistoryQueryRequest.getAppId();
        Long userId = chatHistoryQueryRequest.getUserId();
        LocalDateTime lastCreateTime = chatHistoryQueryRequest.getLastCreateTime();
        String sortField = chatHistoryQueryRequest.getSortField();
        String sortOrder = chatHistoryQueryRequest.getSortOrder();
        // 拼接查询条件
        queryWrapper.eq("id", id)
                .like("message", message)
                .eq("messageType", messageType)
                .eq("appId", appId)
                .eq("userId", userId);
        // 游标查询逻辑 - 只使用 createTime 作为游标
        if (lastCreateTime != null) {
            queryWrapper.lt("createTime", lastCreateTime);
        }
        // 排序
        if (StrUtil.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        } else {
            // 默认按创建时间降序排列
            queryWrapper.orderBy("createTime", false);
        }
        return queryWrapper;
    }
    @Override
    public int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount) {
        try{
            //参数校验
            ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "appId不能为空");
            ThrowUtils.throwIf(chatMemory == null, ErrorCode.SYSTEM_ERROR, "chatMemory不能为空");

            //查询数据
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq("appId", appId)
                    .orderBy("createTime", false)
                    .limit(1, maxCount);
            List<ChatHistory> chatHistoryList = this.list(queryWrapper);
            if (chatHistoryList.isEmpty()) {
                log.info("loadChatHistoryToMemory: appId:{}, no chat history found", appId);
                return 0;
            }
            //反转顺序
            chatHistoryList = chatHistoryList.reversed();
            // 按时间顺序添加到记忆中
            int loadedCount = 0;
            // 先清理历史缓存，防止重复加载
            chatMemory.clear();
            for (ChatHistory history : chatHistoryList) {
                if (ChatHistoryMessageTypeEnum.USER.getValue().equals(history.getMessageType())) {
                    chatMemory.add(UserMessage.from(history.getMessage()));
                    loadedCount++;
                } else if (ChatHistoryMessageTypeEnum.AI.getValue().equals(history.getMessageType())) {
                    chatMemory.add(AiMessage.from(history.getMessage()));
                    loadedCount++;
                }
            }
            log.info("成功为 appId: {} 加载了 {} 条历史对话", appId, loadedCount);
            return loadedCount;
        }catch (Exception e){
            log.error("loadChatHistoryToMemory error: appId:{}, cause:{}",appId, e.getMessage());
            return 0;
        }
    }

    @Override
    public void compressChatHistoryAsync(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.SYSTEM_ERROR, "appId异常");
        Thread.ofVirtual().name("compressChatHistoryAsync" + appId) .start(() -> {
            try {
                compressChatHistory(appId);
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "压缩历史记录失败");
            }
        });
    }

    /**
     * 在专用线程池中执行：拉取最早 COMPRESS_SIZE 条 → 阻塞消费压缩模型流式输出 → 解析 → 删旧写新 → 失效 Redis 侧服务缓存。
     */
    private void compressChatHistory(Long appId) {
        try {
            //基础校验
            App app = appService.getById(appId);
            if (app == null) {
                log.warn("compressChatHistory: 应用不存在 appId={}", appId);
                return;
            }
            Long ownerUserId = app.getUserId();
            if (ownerUserId == null || ownerUserId < 0) {
                log.warn("compressChatHistory: 应用缺少合法 userId appId={}", appId);
                return;
            }
            //构造查询条件
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq("appId", appId)
                    .orderBy("createTime", true);
            Page<ChatHistory> page = this.page(Page.of(1, COMPRESS_SIZE), queryWrapper);
            List<ChatHistory> chatHistoryList = page.getRecords();
            if (chatHistoryList.size() < COMPRESS_SIZE) {
                log.warn("compressChatHistory: 聊天记录不足10条，跳过压缩 appId={}, actual={}", appId, chatHistoryList.size());
                return;
            }
            //获取该次查询最早的时间点，作为压缩记录创建时间
            LocalDateTime createTime = chatHistoryList.getFirst().getCreateTime();
            String chatHistories = chatHistoryList.stream().map(chatHistory ->
                            chatHistory.getMessageType() + ":" + chatHistory.getMessage())
                    .collect(Collectors.joining("\n"));
            AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(0L, CodeGenTypeEnum.COMPRESS);
            List<String> chunks = aiCodeGeneratorService.generateCompressCode(chatHistories)
                    .collectList()
                    .block(Duration.ofMinutes(10));
            String aiMessage = chunks == null ? "" : String.join("", chunks);
            if (StrUtil.isBlank(aiMessage)) {
                log.warn("compressChatHistory: 模型输出为空 appId={}", appId);
                return;
            }
            CompressedCodeResult parsed = (CompressedCodeResult) CodeParserExecutor.executeParser(aiMessage, CodeGenTypeEnum.COMPRESS);
            if (parsed == null || StrUtil.isBlank(parsed.getUserSummary()) || StrUtil.isBlank(parsed.getAiSummary())) {
                log.warn("compressChatHistory: 解析结果不完整 appId={}", appId);
                return;
            }
            for (ChatHistory chatHistory : chatHistoryList) {
                this.removeById(chatHistory.getId());
            }
            saveCompressedChatHistory(appId, parsed.getUserSummary(), ChatHistoryMessageTypeEnum.USER.getValue(), ownerUserId,createTime);
            saveCompressedChatHistory(appId, parsed.getAiSummary(), ChatHistoryMessageTypeEnum.AI.getValue(), ownerUserId,createTime);
            aiCodeGeneratorServiceFactory.removeAiCodeGeneratorService(appId, CodeGenTypeEnum.getEnumByValue(app.getCodeGenType()));
            //更新数据库
            app = appService.getById(appId);
            app.setChatGround(app.getChatGround() - (COMPRESS_SIZE / 2 - 1));
            appService.updateById(app);
            log.info("compressChatHistory: 完成 appId={}", appId);
        } catch (Exception e) {
            log.error("compressChatHistory: 执行失败 appId={}", appId, e);
        }
    }

}
