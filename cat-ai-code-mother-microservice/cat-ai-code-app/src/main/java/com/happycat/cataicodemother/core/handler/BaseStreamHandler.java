package com.happycat.cataicodemother.core.handler;

import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.exception.ThrowUtils;
import com.happycat.cataicodemother.model.entity.App;
import com.happycat.cataicodemother.model.entity.User;
import com.happycat.cataicodemother.service.AppService;
import com.happycat.cataicodemother.service.ChatHistoryService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;

import static com.happycat.cataicodemother.service.impl.ChatHistoryServiceImpl.THRESHOLD_OF_COMPRESS;

/**
 * @author 吴昊
 * @version 1.0
 */
public abstract class BaseStreamHandler {

    @Resource
    @Lazy
    private AppService appService;

    @Resource
    private ChatHistoryService chatHistoryService;

    public Flux<String> doHandle(Flux<String> originFlux,
                                 ChatHistoryService chatHistoryService,
                                 long appId, User loginUser) {
        //校验
        checkCountOfHistory(appId);
        //处理并返回值
        return handle(originFlux, chatHistoryService, appId, loginUser).doFinally(signalType -> {
            //更新对话历史数量
            App app = appService.getById(appId);
            app.setChatGround(app.getChatGround() + 1);
            app.setUpdateTime(LocalDateTime.now());
            appService.updateById(app);
        });
    }

    public abstract Flux<String> handle(Flux<String> originFlux,
                                        ChatHistoryService chatHistoryService,
                                        long appId, User loginUser);

    /**
     * 校验是否需要进行历史记录压缩
     * @param appId appId
     */
    public void checkCountOfHistory(long appId){
        ThrowUtils.throwIf(appId <= 0, ErrorCode.PARAMS_ERROR,"appId不能为空");
        App app = appService.getById(appId);
        if (app.getChatGround() >= THRESHOLD_OF_COMPRESS) {
            chatHistoryService.compressChatHistoryAsync(appId);
        }
    }
}
