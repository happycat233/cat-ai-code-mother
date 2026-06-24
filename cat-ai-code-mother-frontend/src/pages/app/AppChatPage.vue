<template>
  <div id="appChatPage">
    <!-- 顶部栏 -->
    <div class="header-bar">
      <div class="header-left">
        <h1 class="app-name">{{ appInfo?.appName || '网站生成器' }}</h1>
        <a-tag v-if="appInfo?.codeGenType" color="green" class="code-gen-type-tag">
          {{ formatCodeGenType(appInfo.codeGenType) }}
        </a-tag>
      </div>
      <div class="header-right">
        <a-button type="default" @click="showAppDetail">
          <template #icon>
            <InfoCircleOutlined />
          </template>
          应用详情
        </a-button>
        <a-tooltip v-if="!isOwner" title="只能下载自己创建的应用代码" placement="bottom">
          <a-button type="primary" ghost disabled>
            <template #icon>
              <DownloadOutlined />
            </template>
            下载代码
          </a-button>
        </a-tooltip>
        <a-button v-else type="primary" ghost @click="downloadCode" :loading="downloading">
          <template #icon>
            <DownloadOutlined />
          </template>
          下载代码
        </a-button>
        <a-button type="primary" @click="deployApp" :loading="deploying">
          <template #icon>
            <CloudUploadOutlined />
          </template>
          部署
        </a-button>
      </div>
    </div>

    <!-- 主要内容区域 -->
    <div class="main-content">
      <!-- 左侧对话区域 -->
      <div class="chat-section">
        <!-- 消息列表 -->
        <div class="messages-container" ref="messagesContainer" @scroll="onMessagesScroll" @wheel="onMessagesWheel">
          <!-- 加载更多历史消息 -->
          <div v-if="hasMoreHistory" class="load-more-container">
            <a-button type="link" @click="loadMoreHistory" :loading="loadingHistory" size="small">
              加载更多历史消息
            </a-button>
          </div>
          <div v-for="(msg, index) in messages" :key="index" class="message-item">
            <div v-if="msg.type === 'user'" class="user-message">
              <div class="message-content">{{ msg.content }}</div>
              <div class="message-avatar">
                <a-avatar :src="loginUserStore.loginUser.userAvatar">
                  {{ loginUserStore.loginUser.userName?.charAt(0) || 'U' }}
                </a-avatar>
              </div>
            </div>
            <div v-else class="ai-message">
              <div class="message-avatar">
                <a-avatar class="ai-avatar">
                  <template #icon>
                    <RobotOutlined />
                  </template>
                </a-avatar>
              </div>
              <div class="message-content">
                <MarkdownRenderer v-if="msg.content" :content="msg.content" />
                <div v-if="msg.loading" class="loading-indicator">
                  <a-spin size="small" />
                  <span>AI 正在思考...</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 回到底部浮动按钮（用户上滚阅读历史时出现） -->
        <transition name="scroll-btn-fade">
          <a-button
            v-if="showScrollButton"
            class="scroll-to-bottom-btn"
            type="primary"
            shape="circle"
            size="small"
            @click="scrollToBottomForce"
          >
            <template #icon>
              <DownOutlined />
            </template>
          </a-button>
        </transition>

        <!-- 选中元素信息（可视化编辑模式下点元素后展示） -->
        <a-alert
          v-if="selectedElementInfo"
          class="selected-element-alert"
          type="info"
          closable
          @close="clearSelectedElement"
        >
          <template #message>
            <div class="selected-element-info">
              <div class="element-header">
                <span class="element-tag">
                  选中元素：{{ selectedElementInfo.tagName.toLowerCase() }}
                </span>
                <span v-if="selectedElementInfo.id" class="element-id">
                  #{{ selectedElementInfo.id }}
                </span>
                <span v-if="selectedElementInfo.className" class="element-class">
                  .{{ selectedElementInfo.className.split(' ').join('.') }}
                </span>
              </div>
              <div class="element-details">
                <div v-if="selectedElementInfo.textContent" class="element-item">
                  内容: {{ selectedElementInfo.textContent.substring(0, 50) }}
                  {{ selectedElementInfo.textContent.length > 50 ? '...' : '' }}
                </div>
                <div v-if="selectedElementInfo.pagePath" class="element-item">
                  页面路径: {{ selectedElementInfo.pagePath }}
                </div>
                <div class="element-item">
                  选择器:
                  <code class="element-selector-code">{{ selectedElementInfo.selector }}</code>
                </div>
              </div>
            </div>
          </template>
        </a-alert>

        <!-- 用户输入框 -->
        <div class="input-container">
          <div class="input-wrapper">
            <a-tooltip v-if="!isOwner" title="无法在别人的作品下对话哦~" placement="top">
              <a-textarea
                v-model:value="userInput"
                :placeholder="getInputPlaceholder()"
                :rows="4"
                :maxlength="1000"
                @keydown.enter.prevent="sendMessage"
                :disabled="isGenerating || !isOwner"
              />
            </a-tooltip>
            <a-textarea
              v-else
              v-model:value="userInput"
              :placeholder="getInputPlaceholder()"
              :rows="4"
              :maxlength="1000"
              @keydown.enter.prevent="sendMessage"
              :disabled="isGenerating"
            />
            <div class="input-actions">
              <a-button
                type="primary"
                @click="sendMessage"
                :loading="isGenerating"
                :disabled="!isOwner"
              >
                <template #icon>
                  <SendOutlined />
                </template>
              </a-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧网页预览区域 -->
      <div class="preview-section">
        <div class="preview-header">
          <h3>生成后的网页展示</h3>
          <div class="preview-actions">
            <a-button
              v-if="isOwner && previewUrl"
              type="link"
              :danger="isEditMode"
              @click="toggleEditMode"
              :class="{ 'edit-mode-active': isEditMode }"
              style="padding: 0; height: auto; margin-right: 12px"
            >
              <template #icon>
                <EditOutlined />
              </template>
              {{ isEditMode ? '退出编辑' : '编辑模式' }}
            </a-button>
            <a-button v-if="previewUrl" type="link" @click="openInNewTab">
              <template #icon>
                <ExportOutlined />
              </template>
              新窗口打开
            </a-button>
          </div>
        </div>
        <div class="preview-content">
          <div v-if="!previewUrl && !isGenerating" class="preview-placeholder">
            <div class="placeholder-icon">🌐</div>
            <p>网站文件生成完成后将在这里展示</p>
          </div>
          <div v-else-if="isGenerating && !previewUrl" class="preview-loading">
            <a-spin size="large" />
            <p>正在生成网站...</p>
          </div>
          <iframe
            v-else
            :src="previewUrl"
            class="preview-iframe"
            frameborder="0"
            @load="onIframeLoad"
          ></iframe>
        </div>
      </div>
    </div>

    <!-- 应用详情弹窗 -->
    <AppDetailModal
      v-model:open="appDetailVisible"
      :app="appInfo"
      :show-actions="isOwner || isAdmin"
      @edit="editApp"
      @delete="deleteApp"
    />

    <!-- 部署成功弹窗 -->
    <DeploySuccessModal
      v-model:open="deployModalVisible"
      :deploy-url="deployUrl"
      @open-site="openDeployedSite"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/loginUser'
import {
  getAppVoById,
  deployApp as deployAppApi,
  deleteApp as deleteAppApi,
} from '@/api/appController'
import { listAppChatHistory } from '@/api/chatHistoryController'
import { CodeGenTypeEnum, formatCodeGenType } from '@/utils/codeGenTypes'
import request from '@/request'

import MarkdownRenderer from '@/components/MarkdownRenderer.vue'
import AppDetailModal from '@/components/AppDetailModal.vue'
import DeploySuccessModal from '@/components/DeploySuccessModal.vue'
import { API_BASE_URL, getStaticPreviewUrl } from '@/config/env'
import { VisualEditor, type ElementInfo } from '@/utils/visualEditor'

import {
  CloudUploadOutlined,
  SendOutlined,
  ExportOutlined,
  InfoCircleOutlined,
  EditOutlined,
  RobotOutlined,
  DownloadOutlined,
  DownOutlined,
} from '@ant-design/icons-vue'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()

// 应用信息
const appInfo = ref<API.AppVO>()
const appId = ref<string>('')

// 对话消息
interface ChatMessage {
  type: 'user' | 'ai'
  content: string
  loading?: boolean
  createTime?: string
}

const messages = ref<ChatMessage[]>([])
const userInput = ref('')
const isGenerating = ref(false)
const messagesContainer = ref<HTMLElement>()

// 对话历史：游标分页 + 顶部加载更多
const loadingHistory = ref(false)
const hasMoreHistory = ref(false)
const lastCreateTime = ref<string>()
const historyLoaded = ref(false)

// 预览相关
const previewUrl = ref('')
const previewReady = ref(false)

// 部署相关
const deploying = ref(false)
const deployModalVisible = ref(false)
const deployUrl = ref('')

// 滚动相关
const showScrollButton = ref(false)
const autoFollow = ref(true) // 用户是否希望自动跟随流式输出
let lastProgrammaticScrollTop = -1 // 程序化滚动后的 scrollTop，用于区分用户/程序化滚动
let lastScrollHeight = 0 // 上次的 scrollHeight，用于识别 DOM 增长触发的滚动事件

// 组件卸载清理：跟踪活跃的 EventSource 和定时器
let activeEventSource: EventSource | null = null
let doneTimerId: ReturnType<typeof setTimeout> | null = null

// 下载代码相关
const downloading = ref(false)

// 可视化编辑相关
const isEditMode = ref(false)
const selectedElementInfo = ref<ElementInfo | null>(null)
const visualEditor = new VisualEditor({
  onElementSelected: (elementInfo: ElementInfo) => {
    selectedElementInfo.value = elementInfo
  },
})

// 权限相关
const isOwner = computed(() => {
  return appInfo.value?.userId === loginUserStore.loginUser.id
})

const isAdmin = computed(() => {
  return loginUserStore.loginUser.userRole === 'admin'
})

// 应用详情弹窗开关
const appDetailVisible = ref(false)

const showAppDetail = () => {
  appDetailVisible.value = true
}

// 加载对话历史
const loadChatHistory = async (isLoadMore = false) => {
  if (!appId.value || loadingHistory.value) return
  loadingHistory.value = true
  try {
    const params: API.listAppChatHistoryParams = {
      appId: appId.value,
      pageSize: 10,
    }
    if (isLoadMore && lastCreateTime.value) {
      params.lastCreateTime = lastCreateTime.value
    }
    const res = await listAppChatHistory(params)
    if (res.data.code === 0 && res.data.data) {
      const chatHistories = res.data.data.records || []
      if (chatHistories.length > 0) {
        const historyMessages: ChatMessage[] = chatHistories
          .map((chat) => ({
            type: (chat.messageType === 'user' ? 'user' : 'ai') as 'user' | 'ai',
            content: chat.message || '',
            createTime: chat.createTime,
          }))
          .reverse()
        if (isLoadMore) {
          messages.value.unshift(...historyMessages)
        } else {
          messages.value = historyMessages
        }
        lastCreateTime.value = chatHistories[chatHistories.length - 1]?.createTime
        hasMoreHistory.value = chatHistories.length === 10
      } else {
        hasMoreHistory.value = false
      }
      historyLoaded.value = true
    }
  } catch (error) {
    console.error('加载对话历史失败：', error)
    message.error('加载对话历史失败')
  } finally {
    loadingHistory.value = false
  }
}

const loadMoreHistory = async () => {
  await loadChatHistory(true)
}

// 拉取应用基础信息
const fetchAppInfo = async () => {
  const id = route.params.id as string
  if (!id) {
    message.error('应用 ID 不存在')
    router.push('/')
    return
  }

  appId.value = id

  try {
    const res = await getAppVoById({ id: id as unknown as number })
    if (res.data.code === 0 && res.data.data) {
      appInfo.value = res.data.data

      await loadChatHistory()
      if (messages.value.length >= 2) {
        updatePreview()
      }
      if (
        appInfo.value.initPrompt &&
        isOwner.value &&
        messages.value.length === 0 &&
        historyLoaded.value
      ) {
        await sendInitialMessage(appInfo.value.initPrompt)
      }
    } else {
      message.error('获取应用信息失败')
      router.push('/')
    }
  } catch (error) {
    console.error('获取应用信息失败：', error)
    message.error('获取应用信息失败')
    router.push('/')
  }
}

// 自动发起初始 prompt：由 fetchAppInfo 在历史为空且存在 initPrompt 时触发
const sendInitialMessage = async (prompt: string) => {
  messages.value.push({
    type: 'user',
    content: prompt,
  })

  const aiMessageIndex = messages.value.length
  messages.value.push({
    type: 'ai',
    content: '',
    loading: true,
  })

  await nextTick()
  scrollToBottomForce()

  isGenerating.value = true
  await generateCode(prompt, aiMessageIndex)
}

// 用户输入框发送消息
const sendMessage = async () => {
  if (!userInput.value.trim() || isGenerating.value) {
    return
  }

  let userMessage = userInput.value.trim()
  // 如果有选中的元素，把元素上下文拼到提示词后面，让 AI 知道改哪个
  if (selectedElementInfo.value) {
    let elementContext = `\n\n选中元素信息：`
    if (selectedElementInfo.value.pagePath) {
      elementContext += `\n- 页面路径: ${selectedElementInfo.value.pagePath}`
    }
    elementContext += `\n- 标签: ${selectedElementInfo.value.tagName.toLowerCase()}\n- 选择器: ${selectedElementInfo.value.selector}`
    if (selectedElementInfo.value.textContent) {
      elementContext += `\n- 当前内容: ${selectedElementInfo.value.textContent.substring(0, 100)}`
    }
    userMessage += elementContext
  }
  userInput.value = ''

  messages.value.push({
    type: 'user',
    content: userMessage,
  })

  // 发送后清掉选中元素并退出编辑模式（一次编辑一个元素的体验）
  if (selectedElementInfo.value) {
    clearSelectedElement()
    if (isEditMode.value) {
      toggleEditMode()
    }
  }

  const aiMessageIndex = messages.value.length
  messages.value.push({
    type: 'ai',
    content: '',
    loading: true,
  })

  await nextTick()
  scrollToBottomForce()

  isGenerating.value = true
  await generateCode(userMessage, aiMessageIndex)
}

// 调用 SSE 接口生成代码（用浏览器原生 EventSource 处理流式响应）
const generateCode = async (userMessage: string, aiMessageIndex: number) => {
  let eventSource: EventSource | null = null
  let streamCompleted = false
  let reconnectAttempts = 0 // 跟踪瞬断重连次数

  // 记录供 onUnmounted 清理
  activeEventSource = null
  if (doneTimerId) { clearTimeout(doneTimerId); doneTimerId = null }

  try {
    const baseURL = request.defaults.baseURL || API_BASE_URL
    const params = new URLSearchParams({
      appId: appId.value || '',
      message: userMessage,
    })
    const url = `${baseURL}/app/chat/gen/code?${params}`

    eventSource = new EventSource(url, {
      withCredentials: true,
    })
    activeEventSource = eventSource

    // rAF 节流：缓冲 SSE 增量，每帧最多更新一次 DOM，避免高频 markdown 渲染卡死
    let pendingContent = ''
    let rafScheduled = false
    let rafId = 0

    const flushContent = () => {
      messages.value[aiMessageIndex].content = pendingContent
      messages.value[aiMessageIndex].loading = false
      smartScrollToBottom()
      rafScheduled = false
    }

    // 接收每段流式增量
    eventSource.onmessage = function (event) {
      if (streamCompleted) return
      try {
        const parsed = JSON.parse(event.data)
        const content = parsed.d
        if (content !== undefined && content !== null) {
          pendingContent += content
          if (!rafScheduled) {
            rafScheduled = true
            rafId = requestAnimationFrame(flushContent)
          }
        }
      } catch (error) {
        // 单条坏消息不终止整条流，跳过继续
        console.error('解析消息失败，跳过该条:', error)
      }
    }

    // done 事件：流结束，刷新一下应用信息和预览
    eventSource.addEventListener('done', function () {
      if (streamCompleted) return
      streamCompleted = true
      // 取消待处理的 rAF 并立即 flush 最后一批内容
      if (rafScheduled) {
        cancelAnimationFrame(rafId)
        rafScheduled = false
      }
      if (pendingContent) {
        messages.value[aiMessageIndex].content = pendingContent
        messages.value[aiMessageIndex].loading = false
      }
      scrollToBottomForce()
      isGenerating.value = false
      eventSource?.close()
      activeEventSource = null
      // 后端写盘可能还没完，延迟拉一次最新状态
      doneTimerId = setTimeout(async () => {
        doneTimerId = null
        await fetchAppInfo()
        updatePreview()
      }, 1000)
    })

    // business-error：后端限流/业务错误
    eventSource.addEventListener('business-error', function (event: MessageEvent) {
      if (streamCompleted) return
      try {
        // 取消待处理的 rAF，不再渲染缓冲内容
        if (rafScheduled) {
          cancelAnimationFrame(rafId)
          rafScheduled = false
        }
        const errorData = JSON.parse(event.data)
        console.error('SSE 业务错误事件:', errorData)
        const errorMessage = errorData.message || '生成过程中出现错误'
        messages.value[aiMessageIndex].content = `❌ ${errorMessage}`
        messages.value[aiMessageIndex].loading = false
        scrollToBottomForce()
        message.error(errorMessage)
        streamCompleted = true
        isGenerating.value = false
        eventSource?.close()
        activeEventSource = null
      } catch (parseError) {
        console.error('解析错误事件失败:', parseError, '原始数据:', event.data)
        handleError(new Error('服务器返回错误'), aiMessageIndex)
      }
    })

    // 连接错误：区分瞬断（允许重连一次）vs 真实异常
    eventSource.onerror = function () {
      if (streamCompleted || !isGenerating.value) return
      // CONNECTING：连接断开，EventSource 将自动重连
      if (eventSource?.readyState === EventSource.CONNECTING) {
        reconnectAttempts++
        if (reconnectAttempts === 1) {
          // 首次瞬断，让 EventSource 自动重连，不做干预
          return
        }
        // 重连也失败了，放弃
        if (rafScheduled) {
          cancelAnimationFrame(rafId)
          rafScheduled = false
        }
        streamCompleted = true
        if (pendingContent) {
          messages.value[aiMessageIndex].content = pendingContent
          messages.value[aiMessageIndex].loading = false
        }
        scrollToBottomForce()
        isGenerating.value = false
        eventSource?.close()
        activeEventSource = null
        doneTimerId = setTimeout(async () => {
          doneTimerId = null
          await fetchAppInfo()
          updatePreview()
        }, 1000)
      } else {
        handleError(new Error('SSE 连接错误'), aiMessageIndex)
      }
    }
  } catch (error) {
    console.error('创建 EventSource 失败：', error)
    handleError(error, aiMessageIndex)
  }
}

// 流式生成失败统一处理
const handleError = (error: unknown, aiMessageIndex: number) => {
  console.error('生成代码失败：', error)
  messages.value[aiMessageIndex].content = '抱歉，生成过程中出现了错误，请重试。'
  messages.value[aiMessageIndex].loading = false
  showScrollButton.value = false
  message.error('生成失败，请重试')
  isGenerating.value = false
}

// 刷新右侧预览 URL（让 iframe 重新加载最新生成的代码）
// 注：拼一个时间戳 query 强制 iframe 重新发起请求——
//   首次进页面时后端文件还未写完会 404，等 SSE done 再调用本函数时，
//   如果 URL 不变 Vue 响应式不会触发 iframe 重载，加 ?t= 即可绕过这个坑
const updatePreview = () => {
  if (appId.value) {
    const codeGenType = appInfo.value?.codeGenType || CodeGenTypeEnum.HTML
    const baseUrl = getStaticPreviewUrl(codeGenType, appId.value)
    previewUrl.value = `${baseUrl}?t=${Date.now()}`
    previewReady.value = true
  }
}

// 用户滚轮上滚 → 明确意图停止跟随
// Firefox 鼠标滚轮默认 deltaMode=1（行模式），Chrome/Safari 是 deltaMode=0（像素模式）
const onMessagesWheel = (e: WheelEvent) => {
  const threshold = e.deltaMode === WheelEvent.DOM_DELTA_LINE ? -1 : -5
  if (e.deltaY < threshold) {
    autoFollow.value = false
  }
}

// 监听滚动事件：通过对比上次程序化滚动位置来区分用户滚动 vs 程序化/DOM增长滚动
const onMessagesScroll = () => {
  const el = messagesContainer.value
  if (!el) return
  // 程序化滚动到的那一帧：scrollTop 与预期值吻合，跳过
  if (Math.abs(el.scrollTop - lastProgrammaticScrollTop) <= 2) return
  // DOM 增长（Vue patch 后 scrollHeight 变大但 scrollTop 没变）：跳过
  if (el.scrollHeight !== lastScrollHeight) {
    lastScrollHeight = el.scrollHeight
    return
  }
  // 用户发起的滚动
  const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight
  if (distanceFromBottom <= 10) {
    autoFollow.value = true
    showScrollButton.value = false
  } else {
    autoFollow.value = false
  }
}

// 程序化滚动到底部（记录预期位置以供 onMessagesScroll 识别）
const doScrollToBottom = (force: boolean) => {
  const el = messagesContainer.value
  if (!el) return
  if (force) autoFollow.value = true
  if (!autoFollow.value && !force) {
    showScrollButton.value = true
    return
  }
  lastScrollHeight = el.scrollHeight
  lastProgrammaticScrollTop = Math.max(0, el.scrollHeight - el.clientHeight)
  el.scrollTop = el.scrollHeight
  showScrollButton.value = false
}

// 智能滚动：流式输出中每帧调用，仅当 autoFollow 时跟随
const smartScrollToBottom = () => doScrollToBottom(false)

// 强制滚动到底部（流式结束 / 用户点击回底按钮时调用）
const scrollToBottomForce = () => doScrollToBottom(true)

// 部署应用：成功后弹出复制链接的 modal
const deployApp = async () => {
  if (!appId.value) {
    message.error('应用 ID 不存在')
    return
  }
  deploying.value = true
  try {
    const res = await deployAppApi({
      appId: appId.value as unknown as number,
    })
    if (res.data.code === 0 && res.data.data) {
      deployUrl.value = res.data.data
      deployModalVisible.value = true
      message.success('部署成功')
      // 后端在部署后异步起虚拟线程截图并写入 app.cover，前端这里无回调可订阅，
      // 用一次性延迟拉详情作为"温和的感知"，刷不到也不影响主流程
      setTimeout(() => {
        fetchAppInfo()
      }, 8000)
    } else {
      message.error('部署失败：' + res.data.message)
    }
  } catch (error) {
    console.error('部署失败：', error)
    message.error('部署失败，请重试')
  } finally {
    deploying.value = false
  }
}

// 下载应用源码：后端返回的是 zip 二进制流，axios 默认拦截器会把响应当 JSON 解析报错，
// 这里直接用 fetch + blob 让浏览器原生触发文件下载
const downloadCode = async () => {
  if (!appId.value) {
    message.error('应用 ID 不存在')
    return
  }
  downloading.value = true
  try {
    const baseURL = request.defaults.baseURL || API_BASE_URL
    const url = `${baseURL}/app/download/${appId.value}`
    const response = await fetch(url, {
      method: 'GET',
      credentials: 'include',
    })
    if (!response.ok) {
      throw new Error(`下载失败: ${response.status}`)
    }
    // 优先用后端 Content-Disposition 里的 filename，没有就回退到 app-{id}.zip
    const contentDisposition = response.headers.get('Content-Disposition')
    const fileName =
      contentDisposition?.match(/filename="(.+)"/)?.[1] || `app-${appId.value}.zip`
    const blob = await response.blob()
    const downloadUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = downloadUrl
    link.download = fileName
    link.click()
    URL.revokeObjectURL(downloadUrl)
    message.success('代码下载成功')
  } catch (error) {
    console.error('下载失败：', error)
    message.error('下载失败，请重试')
  } finally {
    downloading.value = false
  }
}

// 在新窗口打开当前预览
const openInNewTab = () => {
  if (previewUrl.value) {
    window.open(previewUrl.value, '_blank')
  }
}

// 在新窗口打开已部署站点
const openDeployedSite = () => {
  if (deployUrl.value) {
    window.open(deployUrl.value, '_blank')
  }
}

// iframe 加载完成后绑到可视化编辑器
const onIframeLoad = () => {
  previewReady.value = true
  const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
  if (iframe) {
    visualEditor.init(iframe)
    visualEditor.onIframeLoad()
  }
}

// 跳到编辑页
const editApp = () => {
  if (appInfo.value?.id) {
    router.push(`/app/edit/${appInfo.value.id}`)
  }
}

// 删除当前应用
const deleteApp = async () => {
  if (!appInfo.value?.id) return
  try {
    const res = await deleteAppApi({ id: appInfo.value.id })
    if (res.data.code === 0) {
      message.success('删除成功')
      appDetailVisible.value = false
      router.push('/')
    } else {
      message.error('删除失败：' + res.data.message)
    }
  } catch (error) {
    console.error('删除失败：', error)
    message.error('删除失败')
  }
}

// 切换可视化编辑模式
const toggleEditMode = () => {
  const iframe = document.querySelector('.preview-iframe') as HTMLIFrameElement
  if (!iframe) {
    message.warning('请等待页面加载完成')
    return
  }
  if (!previewReady.value) {
    message.warning('请等待页面加载完成')
    return
  }
  isEditMode.value = visualEditor.toggleEditMode()
}

const clearSelectedElement = () => {
  selectedElementInfo.value = null
  visualEditor.clearSelection()
}

const getInputPlaceholder = () => {
  if (selectedElementInfo.value) {
    return `正在编辑 ${selectedElementInfo.value.tagName.toLowerCase()} 元素，描述您想要的修改...`
  }
  return '请描述你想生成的网站，越详细效果越好哦'
}

// 监听 iframe 通过 postMessage 发回来的元素信息
const handleWindowMessage = (event: MessageEvent) => {
  visualEditor.handleIframeMessage(event)
}

onMounted(() => {
  fetchAppInfo()
  window.addEventListener('message', handleWindowMessage)
  if (messagesContainer.value) {
    lastScrollHeight = messagesContainer.value.scrollHeight
  }
})

// 卸载时清理监听器、SSE 连接、定时器，避免页面切换后残留副作用
onUnmounted(() => {
  window.removeEventListener('message', handleWindowMessage)
  activeEventSource?.close()
  activeEventSource = null
  if (doneTimerId) {
    clearTimeout(doneTimerId)
    doneTimerId = null
  }
})
</script>

<style scoped>
#appChatPage {
  /* 通过 flex 在 BasicLayout 的 main-content 内拉伸到 (100vh - header - footer)，
     避免外层页面出现整体滚动条，左右两栏靠自身 overflow 各自滚动 */
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 16px;
  background: #fdfdfd;
  overflow: hidden;
}

/* 顶部栏 */
.header-bar {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.code-gen-type-tag {
  font-size: 12px;
}

.app-name {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #202123;
}

.header-right {
  display: flex;
  gap: 12px;
}

/* 主体区域 */
.main-content {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 16px;
  padding: 8px;
  overflow: hidden;
}

/* 左侧对话区 */
.chat-section {
  position: relative;
  flex: 2;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border: 1px solid #e5e5e5;
  overflow: hidden;
}

.messages-container {
  flex: 1;
  min-height: 0;
  padding: 16px;
  overflow-y: auto;
}

/* 回到底部浮动按钮 */
.scroll-to-bottom-btn {
  position: absolute;
  bottom: 100px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.scroll-btn-fade-enter-active,
.scroll-btn-fade-leave-active {
  transition: opacity 0.2s ease;
}
.scroll-btn-fade-enter-from,
.scroll-btn-fade-leave-to {
  opacity: 0;
}

.message-item {
  margin-bottom: 12px;
}

.user-message {
  display: flex;
  justify-content: flex-end;
  align-items: flex-start;
  gap: 8px;
}

.ai-message {
  display: flex;
  justify-content: flex-start;
  align-items: flex-start;
  gap: 8px;
}

.message-content {
  max-width: 70%;
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.5;
  word-wrap: break-word;
}

.user-message .message-content {
  background: #10a37f;
  color: white;
}

.ai-message .message-content {
  background: #f7f7f8;
  color: #202123;
  padding: 8px 12px;
}

.message-avatar {
  flex-shrink: 0;
}

.ai-avatar {
  background: #10a37f;
  color: #fff;
}

.loading-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #6e6e80;
}

/* 加载更多历史消息 */
.load-more-container {
  text-align: center;
  padding: 8px 0;
  margin-bottom: 16px;
}

/* 输入区 */
.input-container {
  flex-shrink: 0;
  padding: 16px;
  background: white;
  border-top: 1px solid #f0f0f0;
}

.input-wrapper {
  position: relative;
}

.input-wrapper .ant-input {
  padding-right: 50px;
}

.input-actions {
  position: absolute;
  bottom: 8px;
  right: 8px;
}

/* 右侧预览区 */
.preview-section {
  flex: 3;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border: 1px solid #e5e5e5;
  overflow: hidden;
}

.preview-header {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #e5e5e5;
}

.preview-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #202123;
}

.preview-actions {
  display: flex;
  gap: 8px;
}

.preview-content {
  flex: 1;
  min-height: 0;
  position: relative;
  overflow: hidden;
}

.preview-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #6e6e80;
}

.placeholder-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.preview-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #6e6e80;
}

.preview-loading p {
  margin-top: 16px;
}

.preview-iframe {
  width: 100%;
  height: 100%;
  border: none;
}

.selected-element-alert {
  flex-shrink: 0;
  margin: 0 16px;
}

/* 选中元素信息样式 */
.selected-element-info {
  line-height: 1.4;
}

.element-header {
  margin-bottom: 8px;
}

.element-details {
  margin-top: 8px;
}

.element-item {
  margin-bottom: 4px;
  font-size: 13px;
}

.element-item:last-child {
  margin-bottom: 0;
}

.element-tag {
  font-family: 'Monaco', 'Menlo', monospace;
  font-size: 14px;
  font-weight: 600;
  color: #10a37f;
}

.element-id {
  color: #28a745;
  margin-left: 4px;
}

.element-class {
  color: #ffc107;
  margin-left: 4px;
}

.element-selector-code {
  font-family: 'Monaco', 'Menlo', monospace;
  background: #f7f7f8;
  padding: 2px 4px;
  border-radius: 3px;
  font-size: 12px;
  color: #d73a49;
  border: 1px solid #e5e5e5;
}

/* 编辑模式按钮高亮 */
.edit-mode-active {
  background-color: #52c41a !important;
  border-color: #52c41a !important;
  color: white !important;
}

.edit-mode-active:hover {
  background-color: #73d13d !important;
  border-color: #73d13d !important;
}

/* 响应式 */
@media (max-width: 1024px) {
  .main-content {
    flex-direction: column;
  }

  .chat-section,
  .preview-section {
    flex: 1;
    min-height: 0;
  }
}

@media (max-width: 768px) {
  .header-bar {
    padding: 12px 16px;
  }

  .app-name {
    font-size: 16px;
  }

  .main-content {
    padding: 8px;
    gap: 8px;
  }

  .message-content {
    max-width: 85%;
  }
}
</style>
