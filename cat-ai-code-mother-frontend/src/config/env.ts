/**
 * 环境变量配置
 */

// 应用部署域名（开发环境拼 http://localhost/{deployKey}，生产可改成自家域名）
export const DEPLOY_DOMAIN = import.meta.env.VITE_DEPLOY_DOMAIN || 'http://localhost'

// 后端 API 基础地址
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'

// 静态资源（生成代码预览）地址前缀
export const STATIC_BASE_URL = `${API_BASE_URL}/static`

// 拼出已部署应用的完整访问 URL
export const getDeployUrl = (deployKey: string) => {
  return `${DEPLOY_DOMAIN}/${deployKey}`
}

// 拼出生成代码的实时预览 URL（走后端 StaticResourceController）
export const getStaticPreviewUrl = (codeGenType: string, appId: string) => {
  return `${STATIC_BASE_URL}/${codeGenType}_${appId}/`
}
