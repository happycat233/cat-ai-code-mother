# HappyCat AI 零代码应用生成平台 - 前端

基于 Vue 3 + TypeScript + Ant Design Vue 的 AI 应用生成器前端。

通过自然语言对话即可生成可部署的网页应用，支持 HTML 单文件、原生多文件 (HTML/CSS/JS)、Vue 工程等多种生成模式。

## 技术栈

- **框架**：Vue 3 + TypeScript
- **UI 组件库**：Ant Design Vue 4.x
- **路由**：Vue Router 4
- **状态管理**：Pinia
- **构建工具**：Vite
- **HTTP 客户端**：Axios
- **接口生成**：@umijs/openapi（基于后端 OpenAPI 文档自动生成请求代码）
- **代码规范**：ESLint + Prettier

## 快速开始

```bash
# 安装依赖
npm install

# 启动开发服务器（默认 http://localhost:5173）
npm run dev

# 类型检查 + 构建
npm run build

# 仅构建（跳过类型检查，提速）
npm run pure-build

# 代码检查与格式化
npm run lint
npm run format

# 根据后端 OpenAPI 文档自动生成接口请求代码
npm run openapi2ts
```

## 目录结构

```
src/
├── api/              # 后端接口请求（由 openapi2ts 生成）
├── assets/           # 静态资源
├── components/       # 公共组件
├── config/           # 环境配置
├── layouts/          # 布局组件
├── pages/            # 业务页面
├── router/           # 路由配置
├── stores/           # Pinia 状态管理
├── utils/            # 工具函数
├── App.vue           # 根组件
├── main.ts           # 入口
├── access.ts         # 全局权限校验
└── request.ts        # axios 实例
```

## 环境变量

参考 `src/config/env.example.ts`，在项目根目录配置 `.env.development` / `.env.production`：

| 变量 | 说明 |
|------|------|
| `VITE_API_BASE_URL` | 后端接口前缀，默认 `/api`，开发时通过 vite proxy 转发到后端 |
| `VITE_DEPLOY_DOMAIN` | 应用部署后访问域名前缀 |

## 后端

配套后端项目 `cat-ai-code-mother`，基于 Spring Boot 3 + LangChain4j。

## License

MIT © [happycat233](https://github.com/happycat233)
