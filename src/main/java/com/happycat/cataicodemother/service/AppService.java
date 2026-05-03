package com.happycat.cataicodemother.service;

import com.happycat.cataicodemother.model.dto.app.AppQueryRequest;
import com.happycat.cataicodemother.model.vo.app.AppVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.happycat.cataicodemother.model.entity.App;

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
}
