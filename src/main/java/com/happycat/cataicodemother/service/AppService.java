package com.happycat.cataicodemother.service;

import com.happycat.cataicodemother.model.dto.app.AppAddRequest;
import com.happycat.cataicodemother.model.dto.app.AppQueryRequest;
import com.happycat.cataicodemother.model.entity.User;
import com.happycat.cataicodemother.model.vo.app.AppVO;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.happycat.cataicodemother.model.entity.App;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author <a href="https://github.com/happycat233">程序员happycat</a>
 */
public interface AppService extends IService<App> {
    /**
     * 获取应用脱敏信息
     * @param app 应用
     * @return 应用脱敏信息
     */
    AppVO getAppVO(App app);

    Long createApp(AppAddRequest appAddRequest, User loginUser);

    /**
     * 获取脱敏应用列表
     * @param appList 应用列表
     * @return 脱敏应用列表
     */
    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 获取查询条件
     * @param appQueryRequest 查询条件
     * @return 查询条件
     */
    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    /**
     * 聊天生成代码
     * @param appId 应用id
     * @param message 用户提示词
     * @param loggedInUser 登录用户
     * @return 代码
     */
    Flux<String> chatToGenCode(Long appId, String message, User loggedInUser);

    /**
     * 部署应用
     * @param appId 应用id
     * @param loginUser 登录用户
     * @return 部署路径
     */
    String deployApp(Long appId, User loginUser);

    /**
     * 异步保存截图
     * @param appId appId
     * @param appDeployUrl 部署url
     */
    void generateAppScreenshotAsync(Long appId, String appDeployUrl);

    /**
     * 分页获取推荐应用
     * @param appQueryRequest 查询条件
     * @return 推荐精选分页
     */
    Page<AppVO> listGoodAppVOByPage(AppQueryRequest appQueryRequest);
}
