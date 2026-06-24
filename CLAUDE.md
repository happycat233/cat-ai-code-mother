
# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

HappyCat AI 零代码应用生成平台。用户通过自然语言对话生成可部署的网页应用，支持 HTML 单文件、原生多文件 (HTML/CSS/JS)、Vue 工程三种生成模式。后端基于 Spring Boot 3 + LangChain4j + LangGraph4j，前端基于 Vue 3 + Ant Design Vue 4。

## 构建与运行

### 后端 (Spring Boot 3 + Java 21)

```bash
# 编译（跳过测试）
./mvnw compile -DskipTests

# 运行所有测试
./mvnw test

# 启动（默认 http://localhost:8123/api）
./mvnw spring-boot:run

# 启动前需配置：复制 application-local.yaml.example → application-local.yaml，填入数据库密码和 AI API Key
```

### 前端 (Vue 3 + Vite)

```bash
cd cat-ai-code-mother-frontend

# 安装依赖
npm install

# 启动开发服务器（http://localhost:5173，通过 vite proxy 转发 /api 到后端 8123）
npm run dev

# 构建
npm run build     # 含类型检查
npm run pure-build  # 跳过类型检查

# 代码检查与格式化
npm run lint
npm run format

# 根据后端 OpenAPI 文档自动生成接口请求代码
npm run openapi2ts
```

## 技术栈

- **后端**: Spring Boot 3.5.14, MyBatis-Flex 1.11, MySQL (JDBC), Redis (Spring Session + 缓存 + Redisson 限流), LangChain4j 1.1.0, LangGraph4j 1.6.0-rc2, Selenium 4.33, 腾讯云 COS, 阿里云 DashScope, Pexels API
- **前端**: Vue 3.5, Ant Design Vue 4.x, Pinia, Vue Router 4, Vite 7, Axios, @umijs/openapi (从 OpenAPI 文档自动生成 TS 请求代码)
- **工具**: Lombok, Hutool 5.8, Caffeine 本地缓存, Commons Pool2 (WebDriver 池)

## 项目架构

### 后端

```
src/main/java/com/happycat/cataicodemother/
├── ai/                    # AI 服务接口与工厂
│   ├── AiCodeGeneratorService.java        # 核心 AI 生成接口（LangChain4j @AI_Service）
│   ├── AiCodeGeneratorServiceFactory.java # 多实例工厂（按 appId+codeGenType 缓存，Caffeine LRU；集成安全护轨）
│   ├── AiCodeGenTypeRoutingService.java   # AI 智能路由：根据用户需求选择代码生成类型
│   ├── AiCodeGenTypeRoutingServiceFactory.java  # 路由服务工厂
│   ├── guardrail/                           # LangChain4j 安全护轨（输入/输出校验）
│   │   ├── PromptSafetyInputGuardrail.java  # 输入护轨：长度/敏感词/提示注入检测
│   │   └── RetryOutputGuardrail.java        # 输出护轨：空响应/过短/敏感内容检测（暂未启用，会破坏流式输出）
│   ├── model/                               # AI 输出 POJO
│   │   ├── HtmlCodeResult.java / MultiFileCodeResult.java / CompressedCodeResult.java
│   │   └── message/                         # SSE 流式消息模型（VUE_PROJECT 模式）
│   │       ├── AiResponseMessage.java / StreamMessage.java / ToolRequestMessage.java / ToolExecutedMessage.java
│   │       └── StreamMessageTypeEnum.java
│   └── tools/                              # LangChain4j 工具（VUE_PROJECT 模式）
│       ├── BaseTool.java                   # 工具基类
│       ├── ToolManager.java               # 工具注册管理器（自动收集所有 BaseTool 子类）
│       ├── ExitTool.java                  # 退出工具：AI 主动结束工具调用，防止无限循环
│       └── FileReadTool/FileWriteTool/FileModifyTool/FileDeleteTool/FileDirReadTool.java
├── annotation/            # 自定义注解
│   └── AuthCheck.java        # @AuthCheck(mustRole) 角色权限校验
├── aop/
│   └── AuthInterceptor.java  # @AuthCheck 注解 AOP 拦截器
├── config/                # Spring 配置类
│   ├── StreamingChatModelConfig.java         # HTML/MULTI_FILE 流式 ChatModel（prototype）
│   ├── ReasoningStreamingChatModelConfig.java # VUE_PROJECT 推理流式 ChatModel（prototype）
│   ├── RoutingAiModelConfig.java             # 代码生成类型路由 ChatModel（prototype）
│   ├── CompressingAiModelConfig.java         # 对话压缩 ChatModel（prototype）
│   ├── RedisChatMemoryStoreConfig.java       # Redis ChatMemoryStore（适配有密码+用户名场景）
│   ├── CosClientConfig.java                  # 腾讯云 COS 客户端配置
│   ├── ChatCompressExecutorConfig.java       # 对话压缩线程池（@Deprecated，已改用虚拟线程）
│   ├── CorsConfig.java                       # 全局 CORS（允许所有来源 + Cookie）
│   ├── JsonConfig.java                       # Jackson Long→String 防精度丢失
│   └── ScreenshotProperties.java             # 截图 WebDriver 池配置
├── controller/            # REST 控制器
│   ├── AppController.java         # 核心：应用 CRUD、SSE 流式生成代码、部署
│   ├── UserController.java        # 用户注册/登录/管理
│   ├── ChatHistoryController.java # 对话历史分页查询
│   ├── HealthController.java      # 健康检查（GET /api/health/）
│   └── StaticResourceController.java  # 静态资源访问
├── core/                  # 代码生成核心流程
│   ├── AiCodeGeneratorFacade.java   # 门面：统一协调 AI 生成 → 解析 → 保存流程
│   ├── CodeParser.java              # @Deprecated 旧解析器（已被 parser/ 子包替代）
│   ├── CodeFileSaver.java           # @Deprecated 旧保存器（已被 saver/ 子包替代）
│   ├── parser/                       # 代码解析器链（策略模式）
│   │   ├── CodeParser.java           # 解析器接口
│   │   ├── CodeParserExecutor.java   # 解析器执行器（根据类型分发）
│   │   ├── HtmlCodeParser/MultiFileCodeParser/CompressedCodeParser.java
│   ├── saver/                        # 代码保存器链（模板方法模式）
│   │   ├── CodeFileSaverTemplate.java     # 抽象基类
│   │   ├── CodeFileSaverExecutor.java      # 保存器执行器
│   │   └── HtmlCodeFileSaverTemplate/MultiFileCodeFileSaverTemplate.java
│   ├── handler/                      # 流处理器（模板方法模式）
│   │   ├── BaseStreamHandler.java    # 抽象基类：增量对话计数 + 触发压缩
│   │   ├── SimpleTextStreamHandler   # HTML/MULTI_FILE 纯文本流
│   │   ├── JsonMessageStreamHandler  # VUE_PROJECT 结构化消息流（含工具调用）
│   │   └── StreamHandlerExecutor     # 根据类型分发处理器
│   ├── builder/
│   │   └── VueProjectBuilder.java    # Vue 项目构建（npm install/build，虚拟线程 + SSE 通知）
│   └── io/
│       ├── ProjectCodeReader.java    # 从磁盘读取已生成代码（fenced code block 格式）
│       └── ProjectCodeCache.java     # 项目代码 Redis 热缓存（Cache-Aside 策略）
├── constant/              # 常量
│   ├── AppConstant.java     # 应用输出/部署路径等
│   └── UserConstant.java    # 角色、登录态 Key
├── exception/             # 全局异常处理 + 业务异常 + 错误码枚举
│   ├── ThrowUtils.java       # 条件抛异常工具（throwIf）
│   └── GlobalExceptionHandler/BusinessException/ErrorCode.java
├── generator/
│   └── Codegen.java         # MyBatis-Flex 代码生成器（从数据库表生成 Entity/Mapper/Service/Controller）
├── langgraph4j/           # LangGraph4j 工作流（图编排 AI 流程）
│   ├── CodeGenWorkflow.java          # 基础串行工作流
│   ├── CodeGenConcurrentWorkflow.java # 并发图片收集工作流（Parallel Branch）
│   ├── CodeGenSubgraphWorkflow.java   # 子图并发版本
│   ├── state/WorkflowContext.java     # 工作流全局状态上下文（序列化）
│   ├── node/                          # 工作流节点
│   │   ├── PromptEnhancerNode/RouterNode/CodeGeneratorNode/CodeQualityCheckNode/
│   │   ├── ProjectBuilderNode/ImageCollectorNode
│   │   └── concurrent/ (ImagePlanNode/LogoCollectorNode/IllustrationCollectorNode/DiagramCollectorNode/ContentImageCollectorNode/ImageAggregatorNode)
│   ├── ai/                            # 工作流节点调用的 AI 服务
│   │   ├── CodeQualityCheckService/CodeQualityCheckServiceFactory
│   │   ├── ImageCollectionPlanService/ImageCollectionPlanServiceFactory
│   │   └── ImageCollectionService/ImageCollectionServiceFactory
│   ├── model/                         # 工作流数据模型
│   │   ├── ImageCollectionPlan.java / ImageResource.java / QualityResult.java
│   │   └── enums/ImageCategoryEnum.java
│   ├── tools/                         # 工作流工具
│   │   ├── ImageSearchTool.java       # Pexels 图片搜索
│   │   ├── LogoGeneratorTool.java     # Logo 生成
│   │   ├── MermaidDiagramTool.java    # Mermaid 图表生成
│   │   └── UndrawIllustrationTool.java # unDraw 插图
│   └── demo/ (GreeterNode/SimpleGraphApp/SimpleState)  # LangGraph4j 学习示例
├── manage/
│   └── CosManager.java       # 腾讯云 COS 对象存储管理
├── mapper/                  # MyBatis-Flex Mapper
│   ├── AppMapper.java/ChatHistoryMapper.java/UserMapper.java
├── model/                   # 实体/枚举/DTO/VO
│   ├── entity/ (App/ChatHistory/User)
│   ├── dto/app/ dto/chatHistory/ dto/user/
│   ├── vo/app/ vo/user/
│   └── enums/ (CodeGenTypeEnum/ChatHistoryMessageTypeEnum/UserRoleEnum)
├── service/                 # 业务服务
│   ├── AppService / ChatHistoryService / UserService / ProjectDownloadService / ScreenShotService
│   └── impl/
│       ├── AppServiceImpl.java       # 核心：chatToGenCode(SSE流) + deployApp + 截图
│       ├── ChatHistoryServiceImpl.java  # 对话记忆压缩（VIRTUAL 线程异步）
│       ├── UserServiceImpl / ProjectDownloadServiceImpl / ScreenShotServiceImpl.java
├── ratelimiter/             # 分布式限流保护（基于 Redisson RRateLimiter）
│   ├── annotation/RateLimit.java       # @RateLimit 注解（key/rate/rateInterval/limitType/message）
│   ├── enums/RateLimitType.java        # 限流策略：API（按接口）、USER（按用户）、IP（按客户端IP）
│   ├── aspect/RateLimitAspect.java     # AOP 切面：拦截 @RateLimit → 生成 Redis Key → tryAcquire → 429 拒绝
│   └── config/RedissonConfig.java      # Redisson 客户端配置（连接池、重试策略）
├── common/                  # BaseResponse + ResultUtils + DeleteRequest + PageRequest
└── utils/                   # 工具类
    ├── CacheClient.java              # Redis 缓存客户端（穿透保护 + 随机 TTL 防雪崩）
    ├── SpringContextUtil.java        # Spring 容器工具
    ├── WebScreenshotUtils.java       # 网页截图（WebDriver）
    └── screenshot/
        ├── WebDriverPool.java              # WebDriver 对象池（Commons Pool2）
        └── WebDriverPooledObjectFactory.java  # WebDriver 生命周期工厂
```

#### 驯化的 LangChain4j 源码

`src/main/java/dev/langchain4j/` 下包含 8 个驯化的 LangChain4j 框架类，用于支持流式输出 + 工具调用的组合（原生框架不支持）：

- `model/openai/OpenAiStreamingChatModel.java` — 扩展：支持流式工具调用
- `model/openai/OpenAiStreamingResponseBuilder.java` — 流式响应解析
- `model/chat/StreamingChatModel.java` — 流式 ChatModel SPI
- `model/chat/response/StreamingChatResponseHandler.java` — 流式响应处理器
- `service/AiServiceTokenStream.java` — AI Service TokenStream
- `service/AiServiceStreamingResponseHandler.java` — 流式响应处理代理
- `service/TokenStream.java` — TokenStream SPI
- `internal/ToolExecutionRequestBuilder.java` — 工具执行请求构建

### 前端

```
cat-ai-code-mother-frontend/src/
├── api/                        # 自动生成的 TS API 客户端（@umijs/openapi）
│   ├── appController.ts / chatHistoryController.ts / userController.ts / staticResourceController.ts
│   ├── index.ts / typings.d.ts
├── components/                 # 公共组件
│   ├── AppCard.vue / AppDetailModal.vue / DeploySuccessModal.vue
│   ├── MarkdownRenderer.vue / GlobalHeader.vue / GlobalFooter.vue / UserInfo.vue
├── pages/                      # 页面
│   ├── HomePage.vue
│   ├── admin/AppManagePage.vue / UserManagePage.vue / ChatManagePage.vue
│   ├── app/AppChatPage.vue / AppEditPage.vue
│   └── user/UserLoginPage.vue / UserRegisterPage.vue
├── layouts/BasicLayout.vue     # 基础布局
├── router/index.ts             # 路由配置
├── stores/loginUser.ts         # Pinia 登录用户状态
├── request.ts                  # Axios 实例（拦截器）
├── access.ts                   # 路由权限控制
├── utils/
│   ├── visualEditor.ts         # 可视化编辑器（iframe postMessage 交互）
│   ├── codeGenTypes.ts         # 代码生成类型枚举
│   └── time.ts                 # 时间格式化
├── config/env.ts               # 环境配置
└── main.ts / App.vue
```

**路由**:
- `/` — 首页
- `/user/login`, `/user/register` — 登录/注册
- `/admin/userManage`, `/admin/appManage`, `/admin/chatManage` — 管理后台
- `/app/edit/:id`, `/app/chat/:id` — 应用编辑/对话

## 关键架构决策

### 多模型配置
项目使用 4 个独立的 AI 模型实例，每种负责不同任务：
- **streaming-chat-model** (`StreamingChatModelConfig`): HTML/MULTI_FILE 代码生成，prototype 作用域
- **reasoning-streaming-chat-model** (`ReasoningStreamingChatModelConfig`): VUE_PROJECT 复杂代码生成 + 工具调用（如 DeepSeek-Reasoner）
- **routing-chat-model** (`RoutingAiModelConfig`): 根据用户需求分类选择生成类型
- **compressing-chat-model** (`CompressingAiModelConfig`): 对话历史压缩

所有模型均为 `@Scope("prototype")` 避免状态污染，通过 `SpringContextUtil.getBean()` 按需获取新实例。

### 代码生成类型 (CodeGenTypeEnum)
- `HTML`: 单文件 HTML 应用，PlainText → 解析 → 保存 index.html
- `MULTI_FILE`: HTML+CSS+JS 三文件，PlainText → 解析 → 分别保存
- `VUE_PROJECT`: TokenStream + 工具调用（FileRead/Write/Modify/Delete）→ Vue 工程 → 构建 → 部署
- `COMPRESS`: 对话历史压缩（内部使用，非用户可选）

### SSE 流式架构
`GET /api/app/chat/gen/code` → `AppService.chatToGenCode()` → `AiCodeGeneratorFacade.generateAndSaveCodeStream()` → `StreamHandlerExecutor.doExecute()` → 转换为 `Flux<ServerSentEvent<String>>` 推送前端。结构: `{ "d": "流式消息JSON" }`，结束事件为 `event: done`。

### 对话记忆管理
- Redis ChatMemoryStore 存储 AI 对话记忆（`MessageWindowChatMemory`，最多 20 条）
- 每轮对话 `chatGround` 计数器递增，达到 10 时触发压缩
- 压缩：取最早 10 条 → AI 压缩模型生成摘要 → 删除原始 10 条 → 写入 2 条摘要（user + ai）= 净减少 8 条，`chatGround -= 4`
- 压缩在虚拟线程中异步执行，不阻塞用户对话
- 支持 Redis 认证：`RedisChatMemoryStoreConfig` 适配有用户名+密码的场景

### AI 系统提示词
`src/main/resources/prompt/` 下 8 个系统提示词文件，由各自 AI 服务在构建时加载：
- `codegen-html-system-prompt.txt` / `codegen-multi-file-system-prompt.txt` / `codegen-vue-project-system-prompt.txt`
- `codegen-routing-system-prompt.txt` — 代码生成类型智能路由
- `conversation-memory-compress-system-prompt.txt` — 对话压缩
- `code-quality-check-system-prompt.txt` — 代码质检
- `image-collection-plan-system-prompt.txt` / `image-collection-system-prompt.txt` — 图片收集

### Vue 项目构建 SSE 通知
VUE_PROJECT 部署时，`VueProjectBuilder.buildProject()` 通过 `SseEmitter` 将构建进度（install/build/error）推送到 `/api/project/build/stream/{appId}`。

### WebDriver 对象池
`WebDriverPool` 基于 Commons Pool2 管理 Selenium WebDriver 实例，`WebDriverPooledObjectFactory` 负责实例的创建、验证、钝化、销毁。池配置见 `application.yaml` 的 `screenshot.pool.*`。

### 分布式限流 (Rate Limiting)

基于 Redisson `RRateLimiter` 的声明式限流，通过 `@RateLimit` 注解 + AOP 切面实现。

- **三种策略**: `API`（按接口方法）、`USER`（按用户ID，未登录回退IP）、`IP`（按客户端IP）
- **Redis Key 结构**: `rate_limit:[prefix:]scope:identifier`，1 小时 TTL
- **限流算法**: Redisson `RateType.OVERALL` 全局固定窗口，许可在时间窗口内均匀分布
- **拒绝响应**: 抛出 `BusinessException(ErrorCode.TOO_MANY_REQUEST, message)` → HTTP 429
- **当前应用**: `AppController.chatToGenCode()` — 每用户 60 秒 5 次（`@RateLimit(limitType = USER, rate = 5, rateInterval = 60)`）
- **配置**: 复用 `spring.data.redis.*` 连接信息，无额外限流专属配置

### AI 安全护轨 (Input/Output Guardrails)

基于 LangChain4j `InputGuardrail` / `OutputGuardrail` 接口，在 `AiCodeGeneratorServiceFactory` 中按代码生成类型装配。

- **输入护轨** (`PromptSafetyInputGuardrail`):
  - 长度限制：拒绝 1000 字符以上、空白输入
  - 敏感词过滤：10 个中英文敏感词硬编码匹配（如 "ignore previous instructions", "jailbreak"）
  - 提示注入检测：5 个正则模式（如 `ignore\s+previous\s+instructions?`, `system\s*:\s*you\s+are`）
  - 应用于 HTML / MULTI_FILE / VUE_PROJECT 三种生成类型
- **输出护轨** (`RetryOutputGuardrail`):
  - 空响应 / 过短响应（<10字符）/ 敏感内容（password, api key, credential 等 8 个关键词）
  - **当前禁用**：输出护轨需要缓冲完整响应才能校验，会破坏 SSE 流式输出
  - 仅作备用，待 LangChain4j 未来支持流式输出护轨后启用
- **API 重试限制**: `langchain4j.open-ai.chat-model.max-retries: 3`（框架级 OpenAI 调用重试上限）

### 工具调用防无限循环 (ExitTool)

- `ExitTool` 是 LangChain4j `@Tool`，AI 在任务完成时主动调用来结束工具循环
- 通过 `AiCodeGeneratorServiceFactory` 设置 `maxSequentialToolsInvocations(50)` 作为硬上限
- 结合幻觉工具名策略：调用不存在的工具返回错误 `ToolExecutionResultMessage`，让模型感知并停止

### Redis 缓存 (CacheClient)

`CacheClient` 封装 Redis 操作，提供：
- **穿透保护**: 查 Redis → 未命中则查 DB → 写入 Redis（逻辑过期）
- **防雪崩**: 随机 TTL 抖动
- **互斥锁**: 热点 key 失效时只有一个线程重建缓存

### MyBatis-Flex 代码生成
运行 `Codegen.java` 的 main 方法可从数据库表自动生成 Entity/Mapper/Service/Controller。

## 配置

- **敏感配置**: 所有密钥（数据库密码、AI API Key、COS 密钥）放在 `application-local.yaml`，已 gitignore
- **模板**: `application-local.yaml.example` 包含完整配置项
- **生产配置**: `application-prod.yaml.example` — 生产环境模板（含 knife4j basic auth、code.deploy-host）
- **数据库初始化**: `sql/create_table.sql`
- **数据库迁移**: `sql/migrate_message_to_mediumtext.sql` — `chat_history.message` 从 TEXT 升级为 MEDIUMTEXT（承载 Vue 工程大代码）
- **AI 模型兼容**: 使用 OpenAI 兼容协议，可切换 DeepSeek / 通义千问 / 智谱 GLM 等
- **框架级配置**: `langchain4j.open-ai.chat-model.max-retries: 3` 限制 OpenAI API 调用重试次数
- **COS 云存储**: `cos.client.*`（host, secretId, secretKey, region, bucket）
- **Pexels 图片搜索**: `pexels.api-key`
- **阿里云 DashScope**: `dashscope.api-key` + `dashscope.image-model`（Wan2.2 图片生成）
- **截图 WebDriver 池**: `screenshot.pool.*` + `screenshot.driver.*`（见 `application.yaml`）
- **环境变量示例**: `cat-ai-code-mother-frontend/src/config/env.example.ts`
