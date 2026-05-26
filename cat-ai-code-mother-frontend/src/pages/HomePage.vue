<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { ArrowUpOutlined, ThunderboltOutlined } from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import { addApp, listMyAppVoByPage, listGoodAppVoByPage } from '@/api/appController'
import { getDeployUrl } from '@/config/env'
import AppCard from '@/components/AppCard.vue'

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 用户输入的 prompt
const userPrompt = ref('')
const creating = ref(false)

// 「我的作品」分页数据
const myApps = ref<API.AppVO[]>([])
const myAppsPage = reactive({
  current: 1,
  pageSize: 6,
  total: 0,
})

// 「精选案例」分页数据
const featuredApps = ref<API.AppVO[]>([])
const featuredAppsPage = reactive({
  current: 1,
  pageSize: 6,
  total: 0,
})

// 点快捷 chip 时回填提示词
const setPrompt = (prompt: string) => {
  userPrompt.value = prompt
}

// 创建新应用
const createApp = async () => {
  if (!userPrompt.value.trim()) {
    message.warning('请输入应用描述')
    return
  }
  if (!loginUserStore.loginUser.id) {
    message.warning('请先登录')
    await router.push('/user/login')
    return
  }

  creating.value = true
  try {
    const res = await addApp({
      initPrompt: userPrompt.value.trim(),
    })
    if (res.data.code === 0 && res.data.data) {
      message.success('应用创建成功')
      // 跳到对话页并带上 init=1 标记，由 AppChatPage 触发一次自动 SSE 生成
      const appId = String(res.data.data)
      await router.push(`/app/chat/${appId}?init=1`)
    } else {
      message.error('创建失败：' + res.data.message)
    }
  } catch (error) {
    console.error('创建应用失败：', error)
    message.error('创建失败，请重试')
  } finally {
    creating.value = false
  }
}

// 拉取我的应用
const loadMyApps = async () => {
  if (!loginUserStore.loginUser.id) {
    return
  }
  try {
    const res = await listMyAppVoByPage({
      pageNum: myAppsPage.current,
      pageSize: myAppsPage.pageSize,
      sortField: 'createTime',
      sortOrder: 'desc',
    })
    if (res.data.code === 0 && res.data.data) {
      myApps.value = res.data.data.records || []
      myAppsPage.total = res.data.data.totalRow || 0
    }
  } catch (error) {
    console.error('加载我的应用失败：', error)
  }
}

// 拉取精选应用
const loadFeaturedApps = async () => {
  try {
    const res = await listGoodAppVoByPage({
      pageNum: featuredAppsPage.current,
      pageSize: featuredAppsPage.pageSize,
      sortField: 'createTime',
      sortOrder: 'desc',
    })
    if (res.data.code === 0 && res.data.data) {
      featuredApps.value = res.data.data.records || []
      featuredAppsPage.total = res.data.data.totalRow || 0
    }
  } catch (error) {
    console.error('加载精选应用失败：', error)
  }
}

// 卡片「编辑信息」按钮：跳到编辑页
const viewEdit = (appId: string | number | undefined) => {
  if (appId) {
    router.push(`/app/edit/${appId}`)
  }
}

// 查看作品：用部署后的 deployKey 拼访问地址并在新窗口打开
const viewWork = (app: API.AppVO) => {
  if (app.deployKey) {
    const url = getDeployUrl(app.deployKey)
    window.open(url, '_blank')
  }
}

onMounted(() => {
  loadMyApps()
  loadFeaturedApps()
})
</script>

<template>
  <div id="homePage">
    <div class="container">
      <!-- 标题区 -->
      <div class="hero-section">
        <h1 class="hero-title">一句话，生成你的应用</h1>
        <p class="hero-description">HappyCat AI 应用生成 · 把想法变成可部署的网站</p>
      </div>

      <!-- 提示词输入区 -->
      <div class="input-section">
        <a-textarea
          v-model:value="userPrompt"
          placeholder="例：帮我创建一个个人博客网站"
          :rows="4"
          :maxlength="1000"
          class="prompt-input"
        />
        <div class="input-actions">
          <a-button
            type="primary"
            shape="circle"
            size="large"
            @click="createApp"
            :loading="creating"
          >
            <template #icon>
              <ArrowUpOutlined />
            </template>
          </a-button>
        </div>
      </div>

      <!-- AI 自动选择生成模式 hint：让用户感知到无需手动挑类型 -->
      <p class="ai-hint">
        <ThunderboltOutlined class="ai-hint-icon" />
        AI 会根据你的描述自动选择最合适的生成方式（HTML / 多文件 / Vue 项目）
      </p>

      <!-- 快捷示例 chip -->
      <div class="quick-actions">
        <a-button
          class="chip-btn"
          @click="
            setPrompt(
              '创建一个现代化的个人博客网站，包含文章列表、详情页、分类标签、搜索功能、评论系统和个人简介页面。',
            )
          "
        >
          个人博客网站
        </a-button>
        <a-button
          class="chip-btn"
          @click="
            setPrompt(
              '设计一个企业官网，包含公司介绍、产品服务、新闻资讯、联系我们等页面，支持轮播图与团队介绍。',
            )
          "
        >
          企业官网
        </a-button>
        <a-button
          class="chip-btn"
          @click="
            setPrompt(
              '构建一个在线商城，包含商品展示、购物车、用户登录、订单管理、支付结算与商品搜索筛选。',
            )
          "
        >
          在线商城
        </a-button>
        <a-button
          class="chip-btn"
          @click="
            setPrompt(
              '制作一个作品展示网站，包含作品画廊、项目详情、个人简历与联系方式，支持网格布局和图片预览。',
            )
          "
        >
          作品展示
        </a-button>
      </div>

      <!-- 我的作品 -->
      <div v-if="loginUserStore.loginUser.id" class="section">
        <h2 class="section-title">我的作品</h2>
        <div v-if="myApps.length" class="app-grid">
          <AppCard
            v-for="app in myApps"
            :key="app.id"
            :app="app"
            @view-edit="viewEdit"
            @view-work="viewWork"
          />
        </div>
        <a-empty v-else description="还没有创建过应用，输入提示词开启第一个吧" />
        <div v-if="myAppsPage.total > 0" class="pagination-wrapper">
          <a-pagination
            v-model:current="myAppsPage.current"
            v-model:page-size="myAppsPage.pageSize"
            :total="myAppsPage.total"
            :show-size-changer="false"
            :show-total="(total: number) => `共 ${total} 个应用`"
            @change="loadMyApps"
          />
        </div>
      </div>

      <!-- 精选案例 -->
      <div class="section">
        <h2 class="section-title">精选案例</h2>
        <div v-if="featuredApps.length" class="featured-grid">
          <AppCard
            v-for="app in featuredApps"
            :key="app.id"
            :app="app"
            :featured="true"
            @view-edit="viewEdit"
            @view-work="viewWork"
          />
        </div>
        <a-empty v-else description="暂无精选案例" />
        <div v-if="featuredAppsPage.total > 0" class="pagination-wrapper">
          <a-pagination
            v-model:current="featuredAppsPage.current"
            v-model:page-size="featuredAppsPage.pageSize"
            :total="featuredAppsPage.total"
            :show-size-changer="false"
            :show-total="(total: number) => `共 ${total} 个案例`"
            @change="loadFeaturedApps"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
#homePage {
  width: 100%;
  min-height: 100vh;
  background: #ffffff;
}

.container {
  max-width: 1100px;
  margin: 0 auto;
  padding: 48px 24px 64px;
  width: 100%;
  box-sizing: border-box;
}

/* 标题区 */
.hero-section {
  text-align: center;
  padding: 32px 0 28px;
  margin-bottom: 12px;
}

.hero-title {
  font-size: 40px;
  font-weight: 700;
  margin: 0 0 12px;
  line-height: 1.25;
  color: #202123;
  letter-spacing: -0.5px;
}

.hero-description {
  font-size: 16px;
  margin: 0;
  color: #6e6e80;
  line-height: 1.6;
}

/* 输入区 */
.input-section {
  position: relative;
  margin: 0 auto 20px;
  max-width: 760px;
}

.prompt-input {
  border-radius: 16px;
  border: 1px solid #e5e5e5;
  font-size: 15px;
  padding: 18px 60px 18px 20px;
  background: #ffffff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  resize: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.prompt-input:focus,
.prompt-input:hover {
  border-color: #10a37f;
  box-shadow: 0 0 0 3px rgba(16, 163, 127, 0.12);
}

.input-actions {
  position: absolute;
  bottom: 12px;
  right: 12px;
  display: flex;
  gap: 8px;
  align-items: center;
}

/* AI 自动选择生成模式 hint */
.ai-hint {
  text-align: center;
  font-size: 12.5px;
  color: #6e6e80;
  margin: 0 0 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.ai-hint-icon {
  color: #10a37f;
}

/* 快捷示例 chip */
.quick-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  margin-bottom: 56px;
  flex-wrap: wrap;
}

.chip-btn {
  border-radius: 999px;
  padding: 6px 18px;
  height: auto;
  background: #f7f7f8;
  border: 1px solid #e5e5e5;
  color: #202123;
  font-size: 13px;
  transition:
    background 0.2s ease,
    border-color 0.2s ease,
    color 0.2s ease;
}

.chip-btn:hover {
  background: #ffffff;
  border-color: #10a37f;
  color: #10a37f;
}

/* 区块 */
.section {
  margin-bottom: 48px;
}

.section-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 20px;
  color: #202123;
  letter-spacing: -0.2px;
}

/* 应用网格 */
.app-grid,
.featured-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

/* 响应式 */
@media (max-width: 768px) {
  .hero-title {
    font-size: 28px;
  }
  .hero-description {
    font-size: 14px;
  }
  .app-grid,
  .featured-grid {
    grid-template-columns: 1fr;
  }
}
</style>
