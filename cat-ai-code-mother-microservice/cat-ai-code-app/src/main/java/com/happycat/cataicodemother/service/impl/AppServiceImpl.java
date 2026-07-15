package com.happycat.cataicodemother.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.ai.AiCodeGenTypeRoutingService;
import com.happycat.cataicodemother.ai.AiCodeGenTypeRoutingServiceFactory;
import com.happycat.cataicodemother.ai.utils.io.ProjectCodeCache;
import com.happycat.cataicodemother.core.AiCodeGeneratorFacade;
import com.happycat.cataicodemother.core.builder.VueProjectBuilder;
import com.happycat.cataicodemother.core.handler.StreamHandlerExecutor;
import com.happycat.cataicodemother.exception.BusinessException;
import com.happycat.cataicodemother.exception.ErrorCode;
import com.happycat.cataicodemother.exception.ThrowUtils;
import com.happycat.cataicodemother.innerService.InnerScreenshotService;
import com.happycat.cataicodemother.innerService.InnerUserService;
import com.happycat.cataicodemother.mapper.AppMapper;
import com.happycat.cataicodemother.model.dto.app.AppAddRequest;
import com.happycat.cataicodemother.model.dto.app.AppQueryRequest;
import com.happycat.cataicodemother.model.entity.App;
import com.happycat.cataicodemother.model.entity.User;
import com.happycat.cataicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import com.happycat.cataicodemother.model.vo.app.AppVO;
import com.happycat.cataicodemother.model.vo.user.UserVO;
import com.happycat.cataicodemother.service.AppService;
import com.happycat.cataicodemother.service.ChatHistoryService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.happycat.cataicodemother.constant.AppConstant.CODE_DEPLOY_ROOT_DIR;
import static com.happycat.cataicodemother.constant.AppConstant.CODE_OUTPUT_ROOT_DIR;

/**
 * 应用 服务层实现。
 *
 * @author <a href="https://github.com/happycat233">程序员happycat</a>
 */
@Slf4j
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @DubboReference
    private InnerUserService userService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @DubboReference
    private InnerScreenshotService screenShotService;

    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    @Resource
    private ProjectCodeCache projectCodeCache;

    @Value("${code.deploy-host:http://localhost}")
    private String deployHost;

    /**
     * 获取应用脱敏信息
     *
     * @param app 应用
     * @return 应用脱敏信息
     */
    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        // 关联查询用户信息
        Long userId = app.getUserId();
        if (userId != null) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            appVO.setUser(userVO);
        }
        return appVO;
    }

    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {
        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "初始化 prompt 不能为空");
        // 构造入库对象
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        app.setUserId(loginUser.getId());
        // 应用名称暂时为 initPrompt 前 12 位
        app.setAppName(initPrompt.substring(0, Math.min(initPrompt.length(), 12)));
        // 使用 AI 智能选择代码生成类型（多实例）
        AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
        CodeGenTypeEnum selectedCodeGenType = aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt);
        app.setCodeGenType(selectedCodeGenType.getValue());
        // 插入数据库
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        log.info("应用创建成功，ID: {}, 类型: {}", app.getId(), selectedCodeGenType.getValue());
        return app.getId();
    }

    /**
     * 获取脱敏应用列表
     *
     * @param appList 应用列表
     * @return 脱敏应用列表
     */
    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // 批量获取用户信息，避免 N+1 查询问题
        Set<Long> userIds = appList.stream()
                .map(App::getUserId)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, userService::getUserVO));
        return appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            UserVO userVO = userVOMap.get(app.getUserId());
            appVO.setUser(userVO);
            return appVO;
        }).collect(Collectors.toList());
    }


    /**
     * 获取查询条件
     *
     * @param appQueryRequest 查询条件
     * @return 查询条件
     */
    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        String initPrompt = appQueryRequest.getInitPrompt();
        String codeGenType = appQueryRequest.getCodeGenType();
        String deployKey = appQueryRequest.getDeployKey();
        Integer priority = appQueryRequest.getPriority();
        Long userId = appQueryRequest.getUserId();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        return QueryWrapper.create()
                .eq("id", id)
                .like("appName", appName)
                .like("cover", cover)
                .like("initPrompt", initPrompt)
                .eq("codeGenType", codeGenType)
                .eq("deployKey", deployKey)
                .eq("priority", priority)
                .eq("userId", userId)
                .orderBy(sortField, "ascend".equals(sortOrder));
    }

    /**
     * 聊天生成代码
     *
     * @param appId        应用id
     * @param message      用户提示词
     * @param loggedInUser 登录用户
     * @return 代码
     */
    @Override
    public Flux<String> chatToGenCode(Long appId, String message, User loggedInUser) {
        //参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 Id 不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "提示词不能为空");
        ThrowUtils.throwIf(loggedInUser == null, ErrorCode.PARAMS_ERROR, "用户未登录");
        //获取应用信息
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用不存在");
        }
        //校验用户权限
        if (!app.getUserId().equals(loggedInUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
        }
        //获取生成代码类型
        CodeGenTypeEnum codeGenType = CodeGenTypeEnum.getEnumByValue(app.getCodeGenType());
        if (codeGenType == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的生成类型：" + app.getCodeGenType());
        }
        // 保存用户原始对话（不含注入的代码上下文，避免 chat_history 膨胀）
        chatHistoryService.saveChatHistory(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loggedInUser.getId());
        // 仅 HTML / MULTI_FILE 注入磁盘上的已有代码；VUE_PROJECT 走工具读文件，跳过
        String enrichedMessage = message;
        if (codeGenType == CodeGenTypeEnum.HTML || codeGenType == CodeGenTypeEnum.MULTI_FILE) {
            String existingCode = projectCodeCache.loadOrFetch(appId, codeGenType);
            if (StrUtil.isNotBlank(existingCode)) {
                enrichedMessage = wrapWithExistingCode(message, existingCode);
            }
        }
        // enrichedMessage 只传给 AI，不入库
        Flux<String> originFlux = aiCodeGeneratorFacade.generateAndSaveCodeStream(enrichedMessage, codeGenType, appId);
        return streamHandlerExecutor.doExecute(originFlux, chatHistoryService, appId, loggedInUser, codeGenType);
    }

    /**
     * 将磁盘上的已有代码包装为 AI 上下文，与用户原始指令拼接。
     * 仅用于发给模型的 enrichedMessage，不会写入 chat_history。
     */
    private String wrapWithExistingCode(String userMessage, String existingCode) {
        return """
                你之前已经为该项目生成了以下代码（这是当前磁盘上的最新版本，权威依据，请基于它进行修改）：
                
                <已存在的项目代码>
                %s
                </已存在的项目代码>
                
                以下是用户的最新指令，请严格按指令进行最小改动，并按系统约束一次性输出完整代码：
                %s
                """.formatted(existingCode.trim(), userMessage);
    }

    /**
     * 部署应用
     *
     * @param appId     应用id
     * @param loginUser 登录用户
     * @return 部署路径
     */
    @Override
    public String deployApp(Long appId, User loginUser) {
        //参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 Id 不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "用户未登录");
        //查询是否存在该应用
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        }
        //校验用户权限（仅限本人部署自己的应用）
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "您无权限部署他人应用");
        }
        //查看app是否已部署
        String deployKey = app.getDeployKey();
        if (StrUtil.isBlank(deployKey)) {
            //如果未部署生成deployKey
            deployKey = RandomUtil.randomString(6);
        }
        //获取app类型，构建源文件地址
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        //校验是否存在该app
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "应用代码不存在，请先生成代码");
        }
        //特殊处理 Vue 工程
        CodeGenTypeEnum enumByValue = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (CodeGenTypeEnum.VUE_PROJECT.equals(enumByValue)) {
            //构建Vue项目
            boolean buildProject = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildProject, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请重试。");
            //检查打包是否成功（dist文件石否存在）
            File dist = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!dist.exists(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请重试。");
            sourceDir = dist;
            log.info("Vue 项目部署完成，部署路径：{}", sourceDir.getPath());
        }
        //部署（将代码从output中复制到deploy里）
        String deployDirPath = CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        try {
            FileUtil.copyContent(sourceDir, new File(deployDirPath), true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "部署失败");
        }
        //更新deployKey
        App updateApp = new App();
        updateApp.setId(appId);
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(LocalDateTime.now());
        boolean updateResult = this.updateById(updateApp);
        if (!updateResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "更新部署信息失败");
        }
        //构建应用访问 URL
        String appDeployUrl = String.format("%s/%s/", deployHost, deployKey);
        //异步生成截图并更新应用封面
        generateAppScreenshotAsync(appId, appDeployUrl);
        return appDeployUrl;
    }

    /**
     * 异步保存截图
     * @param appId appId
     * @param appDeployUrl 部署url
     */
    @Override
    public void generateAppScreenshotAsync(Long appId, String appDeployUrl) {
        //异步生成截图并更新应用封面
        Thread.startVirtualThread(()-> {
            //生成并上传网页截图
            String cosUrl = screenShotService.generateAndUploadScreenshot(appDeployUrl);
            //更新应用封面
            App app = new App();
            app.setId(appId);
            app.setCover(cosUrl);
            boolean update = this.updateById(app);
            ThrowUtils.throwIf(!update, ErrorCode.SYSTEM_ERROR, "更新应用封面失败");
        });
    }

    @Override
    public Page<AppVO> listGoodAppVOByPage(AppQueryRequest appQueryRequest) {
        appQueryRequest.normalizeForGoodAppQuery();
        long pageNum = appQueryRequest.getPageNum();
        long pageSize = appQueryRequest.getPageSize();
        // 限制每页最多 20 个
        ThrowUtils.throwIf(pageSize > 20, ErrorCode.PARAMS_ERROR, "每页最多查询 20 个应用");
        QueryWrapper queryWrapper = this.getQueryWrapper(appQueryRequest);
        // 分页查询
        Page<App> appPage = this.page(Page.of(pageNum, pageSize), queryWrapper);
        // 数据封装
        Page<AppVO> appVOPage = new Page<>(pageNum, pageSize, appPage.getTotalRow());
        List<AppVO> appVOList = this.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return appVOPage;
    }

    /**
     * 删除应用，并关联删除对话历史
     *
     * @param id 应用id
     * @return 删除结果
     */
    @Override
    public boolean removeById(Serializable id) {
        //校验参数
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR, "应用 Id 不能为空");
        long appId = Long.parseLong(id.toString());
        ThrowUtils.throwIf(appId <= 0, ErrorCode.PARAMS_ERROR, "应用 Id 不合法");
        //删除关联历史对话
        try {
            chatHistoryService.deleteByAppId(appId);
        } catch (Exception e) {
            log.warn("删除应用 {} 对话历史失败", appId);
        }
        return super.removeById(appId);
    }
}
