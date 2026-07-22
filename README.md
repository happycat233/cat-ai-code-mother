# HappyCat AI — 零代码应用生成平台

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot-3.5.14-brightgreen?logo=springboot" alt="Spring Boot 3.5.14">
  <img src="https://img.shields.io/badge/Vue-3.5-4FC08D?logo=vuedotjs" alt="Vue 3.5">
  <img src="https://img.shields.io/badge/LangChain4j-1.1.0-blue" alt="LangChain4j">
  <img src="https://img.shields.io/badge/LangGraph4j-1.6-blue" alt="LangGraph4j">
  <img src="https://img.shields.io/badge/license-MIT-green" alt="License">
</p>

<p align="center">
  <b>通过自然语言对话，一键生成可部署的网页应用。</b><br>
  支持 HTML 单文件 / 原生多文件 / Vue 工程 三种生成模式，AI 全链路编排，从对话到部署一站式闭环。
</p>
<img width="2519" height="1471" alt="image" src="https://github.com/user-attachments/assets/144ecbad-1005-4ad2-86da-a4a6b56053de" />
<img width="2559" height="1466" alt="image" src="https://github.com/user-attachments/assets/509ef3f7-92ca-4ee3-85dd-55bb961d1e71" />


---

## 📑 目录

- [✨ 核心亮点](#-核心亮点)
- [🏗️ 系统架构](#-系统架构)
- [🛠️ 技术栈](#-技术栈)
- [📖 功能详解](#-功能详解)
  - [1. 多模式 AI 代码生成](#1-多模式-ai-代码生成)
  - [2. LangGraph4j 工作流引擎 🧪](#2-langgraph4j-工作流引擎-实验模块)
  - [3. SSE 流式架构](#3-sse-流式架构)
  - [4. AI 输入校验与工具调用保护](#4-ai-输入校验与工具调用保护)
  - [5. 对话记忆管理](#5-对话记忆管理)
  - [6. 分布式限流](#6-分布式限流)
  - [7. 缓存设计](#7-缓存设计)
  - [8. WebDriver 对象池](#8-webdriver-对象池)
  - [9. API 网关（Higress）](#9-api-网关higress)
- [🚀 快速开始](#-快速开始)
- [📁 项目结构](#-项目结构)
- [🎯 设计模式与工程实践](#-设计模式与工程实践)
- [🗺️ 路线图](#-路线图)

---

## ✨ 核心亮点

- **🧠 三模式代码生成** — HTML 单文件、原生多文件、Vue 工程，AI 智能路由自动选择最优模式
- **🧪 LangGraph4j 工作流引擎** — 独立实验模块，基于状态图实现串行/并发分支/子图嵌套三种工作流，待接入主流程
- **📡 SSE 流式架构** — 扩展改造 LangChain4j 框架源码（8 个核心类），突破框架限制实现**流式输出 + 工具调用**组合，实时推送 AI 生成过程到前端
- **🛡️ AI 输入校验** — 基于 LangChain4j InputGuardrail 的敏感词过滤 + 提示注入检测 + ExitTool 防工具调用无限循环
- **🧩 微服务演进** — 从 Spring Boot 单体渐进式迁移到 Nacos + Dubbo 3.3 微服务架构，7 个模块职责清晰，Higress 网关统一入口
- **📦 一站式闭环** — 对话生成 → 代码解析 → Vue 工程 npm build → 静态部署 → 网页截图，全程自动化

---

## 🏗️ 系统架构

### 当前运行架构（纯 LangChain4j 驱动）

```
                    HTTP /api (SSE)             Spring Boot 3.5 (:8123)
┌──────────┐ ──────────────────────────► ┌────────────────────────────────────┐
│  Vue 3   │                             │  AppController                     │
│ Frontend │ ◄─── SSE (text/event-stream)│     │                              │
│  :5173   │                             │     ▼                              │
└──────────┘                             │  AppServiceImpl                    │
                                         │     │                              │
                                         │     ▼                              │
                                         │  AiCodeGeneratorFacade (门面)      │
                                         │     │          │                   │
                                         │     │          ├─ AiCodeGenType    │
                                         │     │          │   RoutingService  │
                                         │     │          │   (创建时路由)     │
                                         │     │          │                   │
                                         │     │   ┌──────▼──────────────┐    │
                                         │     │   │ ServiceFactory      │    │
                                         │     │   │ (Caffeine LRU 缓存)  │   │
                                         │     │   └──────┬──────────────┘    │
                                         │     │          │                   │
                                         │  ┌──▼──────────▼──────────┐        │
                                         │  │ StreamHandlerExecutor  │        │
                                         │  │ (模板方法模式)          │        │
                                         │  └─┬──────────────────┬───┘        │
                                         │    │                  │            │
                                         │    ▼                  ▼            │
                                         │ SimpleText        JsonMessage      │
                                         │ StreamHandler     StreamHandler    │
                                         │ (HTML/MULTI)      (VUE_PROJECT)    │
                                         │    │                  │            │
                                         └────┼──────────────────┼────────────┘
                                              │                  │
                                    ┌─────────▼──────────┐  ┌───▼──────────────┐
                                    │ AiCodeGenerator    │  │ AiCodeGenerator  │
                                    │ Service            │  │ Service          │
                                    │ (@AI_Service)      │  │ (@AI_Service)    │
                                    │                    │  │ + Tools          │
                                    │ StreamingChatModel │  │ ReasoningStream  │
                                    │ (GPT-4o-mini等)    │  │ ChatModel        │
                                    │                    │  │ (DeepSeek-R1等)  │
                                    └────────┬───────────┘  └───┬──────────────┘
                                             │                  │
                                    ┌────────▼──────────────────▼──────┐
                                    │         LLM 提供商                │
                                    │   DeepSeek / OpenAI / 通义千问    │
                                    └──────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│  基础设施                                                            │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────────────┐     │
│  │  MySQL 8 │  │ Redis 7  │  │ 腾讯云    │  │ WebDriver 池     │     │
│  │ (业务数据)│  │ Session  │  │ COS      │  │ (Commons Pool2)  │     │
│  │          │  │ 缓存     │   │ (部署产物)│ │ (网页截图)        │     │
│  │          │  │ 限流     │   │          │  │                  │     │
│  │          │  │ 对话记忆  │  │          │  │                  │     │
│  └──────────┘  └──────────┘  └──────────┘  └──────────────────┘     │
└─────────────────────────────────────────────────────────────────────┘
```

> 🧪 **LangGraph4j 实验模块**：`langgraph4j/` 包下的工作流引擎（串行/并发/子图）为独立实验代码，仅在单元测试中运行，**未接入当前 HTTP 请求链路**。详见 [功能详解 §2](#2-langgraph4j-工作流引擎实验模块)。

### 微服务架构

<img width="1740" height="1056" alt="image" src="https://github.com/user-attachments/assets/ccbf04e7-92e5-499e-bdb3-6370dfd77511" />

**调用链路**：
1. 浏览器访问前端 → Vue 3 页面（独立部署，不在网关内）
2. 前端发起 `/api/*` 请求 → **Higress 网关**（统一鉴权 / 限流 / 路由）
3. Higress 通过 **Nacos 服务发现** 自动路由到 User Service (:8124) 和 App Service (:8125)
4. App Service 通过 **Dubbo RPC (triple)** 内部调用 Screenshot Service — 对前端透明
5. Higress 同时支持**手动配置上游**：未注册到 Nacos 的服务（如前端 Dev Server）可直接配置 upstream

> 💡 **关于共享数据库**：当前微服务迁移过程中，User / App / Screenshot 共享同一 MySQL 实例，这是从单体拆分过渡期的折中方案。后续各服务将逐步迁移到独立数据库，通过 Dubbo RPC 替代直接跨表查询。

### AI 代码生成流程

```mermaid
graph LR
    A[用户对话] --> B[AI 路由分类<br/>AiCodeGenTypeRoutingService]
    B -->|简单静态| C[HTML 单文件]
    B -->|多页简单| D[多文件 HTML+CSS+JS]
    B -->|复杂交互| E[Vue 工程]

    C --> F[StreamingChatModel<br/>LangChain4j]
    D --> F
    E --> G[ReasoningStreaming<br/>ChatModel + Tools<br/>LangChain4j]

    F --> H[SSE 纯文本流<br/>SimpleTextStreamHandler]
    G --> I[SSE 结构化消息流<br/>JsonMessageStreamHandler]

    H --> J[代码解析<br/>CodeParser]
    I --> J
    J --> K[代码保存<br/>CodeFileSaver]

    E --> L[npm build<br/>VueProjectBuilder]
    L --> M[静态部署]

    H --> N[对话记忆<br/>Redis ChatMemory]
    I --> N
    N --> O[增量计数 →<br/>触发压缩]
```

---

## 🛠️ 技术栈

| 层级 | 技术 | 选型理由 |
|------|------|----------|
| **后端框架** | Spring Boot 3.5 + Java 21 | 生态成熟，虚拟线程支持，微服务基础设施完善 |
| **AI 编排** | LangChain4j 1.1 + LangGraph4j 1.6 | Java 生态最佳 AI SDK，原生支持流式输出、工具调用、图编排 |
| **ORM** | MyBatis-Flex 1.11 | 比 MyBatis-Plus 更灵活，链式查询简洁 |
| **数据库** | MySQL 8 + Redis 7 | MySQL 存储核心业务数据；Redis 承担 Session、缓存、限流、对话记忆 |
| **前端** | Vue 3.5 + Ant Design Vue 4 + Vite 7 | TypeScript 类型安全，Ant Design 企业级 UI，Vite 极速构建 |
| **API 文档** | Knife4j + SpringDoc OpenAPI | 自动生成 API 文档 + 在线调试；前端通过 @umijs/openapi 自动生成 TS 请求代码 |
| **微服务** | Nacos + Dubbo 3.3 (Triple) + Higress | 阿里 Spring Cloud Alibaba 技术栈，渐进式拆分；Higress 云原生网关统一入口 |
| **对象存储** | 腾讯云 COS | 部署产物 + 截图持久化存储 |
| **图片搜索** | Pexels API + unDraw + DashScope | 多源图片集合：免费图库 + SVG 插图 + AI 生图 |
| **网页截图** | Selenium 4 + Commons Pool2 | WebDriver 对象池化，复用浏览器实例降低开销 |

---

## 📖 功能详解

### 1. 多模式 AI 代码生成

系统根据用户需求复杂度自动选择生成模式：

| 模式 | 适用场景 | 技术特点 |
|------|----------|----------|
| **HTML 单文件** | 简单静态页面、落地页 | 单文件输出，CSS/JS 内联，零依赖 |
| **多文件原生** | 多页面、需要分离样式 | index.html + style.css + script.js，代码块独立解析 |
| **Vue 工程** | 复杂交互、数据驱动应用 | Vite + Vue Router，AI 自主操作文件系统（读/写/改/删），完成后自动 npm build |

**AI 路由**：使用低成本的分类模型（如 DeepSeek-Chat）对用户需求分类，再路由到对应的生成服务，避免用大模型做简单分类任务。

### 2. LangGraph4j 工作流引擎 🧪（实验模块）

> ⚠️ **此模块未接入当前 HTTP 请求链路**，仅在单元测试中独立运行，是面向未来的架构探索。当前生产代码生成走纯 LangChain4j 路径（见[架构图](#当前运行架构纯-langchain4j-驱动)）。

基于状态图（StateGraph）的 AI 流程编排，支持三种工作流：

```
基础串行工作流:
  START → 图片收集 → 提示增强 → 路由 → 代码生成 ⇄ 质量检查 → 构建 → END
                                                    ↺ (失败重试)

并发图片收集工作流:
  START → 图片规划 ──┬→ 内容图片收集 (Pexels)
                     ├→ 插图收集 (unDraw)        ──→ 聚合 → 提示增强 → ...
                     ├→ 图表生成 (Mermaid)
                     └→ Logo 生成 (DashScope)

子图嵌套工作流:
  将并发分支封装为独立子图，父图统一编排，模块化程度更高
```

**关键设计**：
- 所有节点共享 `WorkflowContext`（序列化状态对象），支持断点恢复
- 质量检查 → 代码生成的反馈循环：质检失败时自动将错误信息注入提示词要求修复
- 并发图片收集使用 `CompletableFuture` + 线程池，4 路并行采集

### 3. SSE 流式架构

**核心挑战**：LangChain4j 原生不支持「流式输出 + 工具调用」同时启用。

**解决方案**：扩展改造了 8 个 LangChain4j 框架类（位于 `dev.langchain4j/` 包下），关键改动：
- `OpenAiStreamingChatModel` — 扩展支持流式工具调用响应解析
- `OpenAiStreamingResponseBuilder` — SSE 增量解析适配
- `AiServiceTokenStream` + `AiServiceStreamingResponseHandler` — 代理层编排流式调用

**数据流**：
```
LLM → TokenStream → StreamHandler → Flux<ServerSentEvent<String>> → 前端 EventSource
                         │
                   ┌─────┴──────┐
                   │  两种模式： │
                   │  PlainText │ → { "d": "文本增量" }
                   │ JsonMessage│ → { "d": "结构化消息JSON" }
                   └────────────┘
                    结束: event:done
```

**额外 SSE 通道**：Vue 项目 `npm build` 进度通过独立 SSE 端点实时推送（`/api/project/build/stream/{appId}`）。

### 4. AI 输入校验与工具调用保护

**输入校验**（基于 LangChain4j InputGuardrail 接口）：
- 长度限制：>0 且 ≤1000 字符，拒绝空白输入
- 敏感词过滤：10 个中英文敏感词硬编码匹配，拒绝含违规内容的请求
- 提示注入检测：5 个正则模式（如 `ignore previous instructions`、`system: you are` 等），防止用户绕过系统提示词

**工具调用保护**：
- `maxSequentialToolsInvocations(50)` 硬上限，防止死循环
- ExitTool：AI 任务完成后主动声明退出，避免无效工具调用
- 幻觉阻力：AI 调用不存在的工具时返回错误消息，让模型感知并纠正

> ⚠️ 输出侧校验（空响应/过短/敏感内容检测）暂未启用 —— 基于 `OutputGuardrail` 的校验需要缓冲完整响应，会破坏 SSE 流式输出体验。待 LangChain4j 支持流式输出护轨后补上。

### 5. 对话记忆管理

**存储与压缩**：
- **存储**：Redis ChatMemoryStore + `MessageWindowChatMemory`（窗口 20 条）
- **压缩策略**：每 10 轮对话触发一次压缩
  - 取最早 10 条消息 → AI 压缩模型生成摘要（严格 fidelity-first）
  - 删除原 10 条 → 写入 2 条摘要（user + ai）= **净减少 8 条**
  - `chatGround` 计数器 −4，窗口回归安全水位
- **异步执行**：Java 21 虚拟线程，不阻塞用户对话
- **上下文注入**：HTML/MULTI_FILE 模式的重生成请求，当前磁盘代码作为 context 注入提示词（不占 chat_history 配额）

**游标分页查询**：

区别于传统的 `LIMIT offset, size` 方案，游标分页解决两个问题：

1. **偏移量漂移**：翻页过程中有新记录插入时，传统 offset 分页会导致同一条记录出现在两页，或漏掉记录（"分页断裂"）。游标以 `createTime` 为锚点，新增记录不影响已查询过的时间范围。
2. **大偏移量性能**：offset 分页大偏移量时仍需扫描并丢弃前面所有行；游标通过组合索引直接定位，扫描行数恒定为 `pageSize`。

采用 **Cursor-based Pagination**：

```
GET /api/chatHistory/app/{appId}?pageSize=20&lastCreateTime=2026-07-19T10:30:00
```

| 参数 | 类型 | 说明 |
|------|------|------|
| `appId` | Long | 路径参数，目标应用 ID |
| `pageSize` | int | 每页条数（1-50，默认 10） |
| `lastCreateTime` | LocalDateTime | 游标：上一页最后一条记录的 `createTime`，首次请求不传 |

**查询逻辑**（MyBatis-Flex `QueryWrapper`）：
```java
queryWrapper.eq("appId", appId)
            .lt("createTime", lastCreateTime)  // 游标：只查早于此时间点的记录
            .orderBy("createTime", false);      // 降序，最新在前
```

**数据库索引**：
```sql
INDEX idx_appId_createTime (appId, createTime)  -- 组合索引覆盖 WHERE + ORDER BY，避免 filesort
```

游标查询流程：首次请求不带 `lastCreateTime` → 返回最新 N 条 → 前端取最后一条的 `createTime` 作为下次请求的游标 → 重复至返回条数 < `pageSize` 时终止。

### 6. 分布式限流

基于 Redisson `RRateLimiter` + 声明式注解：

```java
@RateLimit(limitType = USER, rate = 5, rateInterval = 60, message = "请求过于频繁，请稍后再试")
@GetMapping(value = "/chat/gen/code", produces = TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> chatToGenCode(...) { ... }
```

- **三种策略**：`API`（按接口）/ `USER`（按用户 ID）/ `IP`（按客户端 IP）
- **实现**：AOP 切面 → 生成 Redis Key → `tryAcquire()` → 拒绝抛 `BusinessException` → HTTP 429
- **Redis Key** 1 小时 TTL，过期自动清理

### 7. 缓存设计

`CacheClient` 封装 Redis 操作，提供：
- **穿透保护**：Redis 未命中 → 查 DB → 回写 Redis（逻辑过期）
- **防雪崩**：随机 TTL 抖动，避免批量过期
- **互斥锁**：热点 Key 失效时只有一个线程重建缓存（Cache-Aside 策略）

### 8. WebDriver 对象池

- Commons Pool2 管理 Selenium WebDriver 实例
- 池配置：max 2 实例（避免资源耗尽），30 秒页面加载超时
- 生命周期管理：`WebDriverPooledObjectFactory` 负责创建/验证/钝化/销毁
- 截图通过 Dubbo RPC 暴露给其他微服务调用，上传至腾讯云 COS

### 9. API 网关（Higress）

选用 [Higress](https://higress.io/)（基于 Envoy 的云原生 API 网关），通过 Nacos 服务发现 + 手动路由配置实现统一入口。

**为什么选 Higress**：
- 零代码集成：无需在项目中引入网关依赖（如 Spring Cloud Gateway），通过控制台配置即可
- 原生支持 Nacos 服务发现，自动同步已注册服务的地址变更
- 支持未注册服务的静态 upstream：前端开发服务器、已部署的静态产物也可纳入统一路由

**路由策略**：

```
浏览器 → 前端 (独立部署) → /api/* → Higress → Nacos → User Service (:8124)
                                                     → App Service (:8125)
                                                                │
                                                          Dubbo RPC
                                                                ▼
                                                       Screenshot (:8127)
```

- **Nacos 自动路由**：User 和 App 在 Nacos 注册后，Higress 自动发现并创建路由规则，无需手动维护地址
- **手动配置路由**：未注册到 Nacos 的服务（前端 Dev Server、已部署的静态产物），在 Higress 控制台手动添加 upstream
- **内部服务隔离**：Screenshot Service 不直接对外暴露 HTTP，仅通过 Dubbo RPC 被 App Service 内部调用，对前端透明
- **跨域处理**：CORS 配置在网关层统一处理，后端服务无需各自配置

---

## 🚀 快速开始

### 环境要求

- **JDK** 21+
- **Maven** 3.8+
- **Node.js** 22+
- **MySQL** 8.0+
- **Redis** 7.0+
- **Chrome/Chromium**（网页截图需要）

### 后端启动

```bash
# 1. 克隆仓库
git clone git@github.com:happycat233/cat-ai-code-mother.git
cd cat-ai-code-mother

# 2. 初始化数据库
mysql -u root -p < sql/create_table.sql

# 3. 配置敏感信息
cp src/main/resources/application-local.yaml.example src/main/resources/application-local.yaml
# 编辑 application-local.yaml，填入数据库密码、AI API Key 等

# 4. 启动后端
./mvnw spring-boot:run
# 服务运行在 http://localhost:8123/api
# API 文档: http://localhost:8123/api/doc.html
```

### 前端启动

```bash
cd cat-ai-code-mother-frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
# 前端运行在 http://localhost:5173
# Vite 代理 /api → localhost:8123
```

### 配置说明

| 配置文件 | 用途 |
|----------|------|
| `application.yaml` | 主配置（端口、数据源、WebDriver 池参数） |
| `application-local.yaml` | 本地敏感配置（数据库密码、AI API Key、COS 密钥），已 gitignore |
| `application-prod.yaml.example` | 生产环境模板 |
| `sql/create_table.sql` | 数据库建表 |

支持 OpenAI 兼容协议的模型均可接入（DeepSeek / 通义千问 / 智谱 GLM / GPT 系列），修改 `langchain4j.open-ai.*.base-url` + `model-name` 即可切换。

### 快速体验

```bash
# 启动前后端后：
1. 打开 http://localhost:5173 → 注册/登录
2. 创建应用 → 输入自然语言需求（如"做一个待办事项管理页面"）
3. 等待 AI 流式生成 → 实时预览代码 → 部署 → 截图
```

---

## 📁 项目结构

```
cat-ai-code-mother/
├── src/main/java/com/happycat/cataicodemother/
│   ├── ai/                     # AI 服务 + 输入校验 + 工具(Tool)
│   │   └── guardrail/          # 输入/输出 Guardrail
│   ├── controller/             # REST 控制器 (App/User/ChatHistory)
│   ├── core/                   # 代码生成核心
│   │   ├── parser/             # 代码解析器链 (策略模式)
│   │   ├── saver/              # 代码保存器 (模板方法模式)
│   │   ├── handler/            # SSE 流处理器 (模板方法模式)
│   │   ├── builder/            # Vue 项目构建器
│   │   └── io/                 # 代码读写 + Redis 热缓存
│   ├── langgraph4j/            # 🧪 LangGraph4j 实验模块（未接入主流程）
│   │   ├── node/               # 工作流节点
│   │   └── state/              # WorkflowContext 状态
│   ├── config/                 # Spring 配置 (4个独立AI模型实例)
│   ├── ratelimiter/            # Redisson 分布式限流
│   ├── service/                # 业务服务层
│   ├── model/                  # 实体/DTO/VO/枚举
│   ├── common/                 # 通用响应 + 工具类
│   ├── utils/
│   │   └── screenshot/         # WebDriver 对象池
│   └── dev/langchain4j/        # 🔧 扩展改造的框架源码 (8个类)
│
├── cat-ai-code-mother-frontend/  # Vue 3 前端
│   └── src/
│       ├── pages/              # 页面组件
│       ├── components/         # 公共组件
│       ├── api/                # 自动生成 TS API 客户端
│       ├── router/             # 路由配置
│       └── stores/             # Pinia 状态管理
│
├── cat-ai-code-mother-microservice/  🚧 微服务拆分
│   ├── cat-ai-code-app/        # 应用服务 (核心引擎, :8125)
│   ├── cat-ai-code-user/       # 用户服务 (:8124)
│   ├── cat-ai-code-screenshot/ # 截图服务 (:8127)
│   ├── cat-ai-code-ai/         # AI 服务库
│   ├── cat-ai-code-client/     # Dubbo RPC 接口
│   ├── cat-ai-code-common/     # 共享工具库
│   └── cat-ai-code-model/      # 共享实体/DTO/VO
│
├── sql/                        # 数据库脚本
├── src/main/resources/prompt/  # 8 个 AI 系统提示词
└── pom.xml
```

---

## 🎯 设计模式与工程实践

| 模式 | 应用位置 | 说明 |
|------|----------|------|
| **策略模式** | `core/parser/` — 三种代码解析器 | 根据 `CodeGenType` 动态选择解析策略 |
| **模板方法** | `core/handler/BaseStreamHandler` — SSE 流处理 | 抽象基类定义流程骨架，子类实现差异逻辑（PlainText vs JsonMessage） |
| **模板方法** | `core/saver/CodeFileSaverTemplate` — 代码保存 | 统一保存流程，子类覆盖具体写入方式 |
| **工厂模式** | `AiCodeGeneratorServiceFactory` + `RoutingServiceFactory` | Caffeine LRU 缓存工厂，按 appId+type 创建/复用 AI 实例 |
| **门面模式** | `core/AiCodeGeneratorFacade` | 统一封装 AI 生成 → 解析 → 保存全流程 |
| **对象池** | `utils/screenshot/WebDriverPool` (Commons Pool2) | WebDriver 实例池化管理 |
| **AOP 切面** | `ratelimiter/aspect/RateLimitAspect` | 声明式限流，非侵入式 |
| **Cache-Aside** | `utils/CacheClient` | Redis 热缓存 + DB 回源，穿透/雪崩保护 |
| **建造者** | `core/builder/VueProjectBuilder` | Vue 工程 npm install/build 构建器 |

---

## 🗺️ 路线图

**已完成 ✅**
- [x] 三种 AI 代码生成模式（HTML / 多文件 / Vue 工程）
- [x] AI 智能路由（自动判断用户需求适合哪种生成模式）
- [x] SSE 流式输出（扩展改造 LangChain4j 源码支持流式 + 工具调用）
- [x] LangGraph4j 工作流引擎实验模块（串行 / 并发分支 / 子图嵌套，待接入主流程）
- [x] AI 输入校验（InputGuardrail + ExitTool 防工具无限循环）
- [x] 对话记忆智能压缩（虚拟线程异步）
- [x] 分布式限流（Redisson + 声明式注解 + AOP）
- [x] WebDriver 对象池网页截图
- [x] Redis 热缓存（穿透保护 + 防雪崩）
- [x] API 网关统一入口（Higress + Nacos，集中鉴权/限流/路由）

---

## 📄 License

MIT © [happycat233](https://github.com/happycat233)

---

<p align="center">
  <sub>Built with ❤️ by <a href="https://github.com/happycat233">happycat233</a></sub>
</p>
