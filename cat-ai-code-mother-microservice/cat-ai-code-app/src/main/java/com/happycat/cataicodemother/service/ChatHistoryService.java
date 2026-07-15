package com.happycat.cataicodemother.service;

import com.happycat.cataicodemother.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.happycat.cataicodemother.model.entity.ChatHistory;
import com.happycat.cataicodemother.model.entity.User;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 * @author <a href="https://github.com/happycat233">程序员happycat</a>
 */
public interface ChatHistoryService extends IService<ChatHistory> {
    /**
     * 保存聊天历史记录的方法
     *
     * @param appId       应用程序ID，用于标识不同的应用
     * @param message 聊天消息内容，需要保存的具体聊天内容
     * @param messageType    区分用户信息和AI回复
     * @param userId      用户Id
     * @return 返回一个布尔值，表示保存操作是否成功成功
     */
    boolean saveChatHistory(Long appId, String message, String messageType, Long userId);

    /**
     * 保存压缩后聊天历史记录的方法
     *
     * @param appId       应用程序ID，用于标识不同的应用
     * @param message 聊天消息内容，需要保存的具体聊天内容
     * @param messageType    区分用户信息和AI回复
     * @param userId      用户Id
     * @param createTime 创建时间
     * @return 返回一个布尔值，表示保存操作是否成功成功
     */
    boolean saveCompressedChatHistory(Long appId, String message, String messageType, Long userId, LocalDateTime createTime);

    /**
     * 根据应用ID按创建时间游标分页查询聊天历史记录
     * @param appId 应用ID
     * @param pageSize 每页大小
     * @param lastCreateTime 上一条查询最早时间
     * @param loginUser 登录用户
     * @return 返回一个分页对象，包含查询到的聊天历史记录
     */
    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
                                               LocalDateTime lastCreateTime,
                                               User loginUser);

    /**
     * 根据应用ID删除对话历史记录
     * @param appId 应用ID
     * @return 操作是否成功
     */
    boolean deleteByAppId(Long appId);

    /**
     * 根据查询条件获取查询包装器
     * @param chatHistoryQueryRequest 查询条件
     * @return 查询包装器
     */
    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    /**
     * 加载历史对话到redis中
     * @param appId appId
     * @param chatMemory chatMemory
     * @param maxCount 最大加载数
     * @return 加载的条数
     */
    int loadChatHistoryToMemory (Long appId, MessageWindowChatMemory chatMemory, int maxCount);

    /**
     * 压缩聊天历史
     * @param appId appId
     */
    void compressChatHistoryAsync(Long appId);
}
