<template>
  <div id="chatManagePage">
    <!-- 顶部搜索表单 -->
    <a-form layout="inline" :model="searchForm" @finish="doSearch">
      <a-form-item label="消息内容">
        <a-input v-model:value="searchForm.message" placeholder="输入消息关键词" allow-clear />
      </a-form-item>
      <a-form-item label="消息类型">
        <a-select
          v-model:value="searchForm.messageType"
          placeholder="选择消息类型"
          style="width: 140px"
          allow-clear
        >
          <a-select-option value="user">用户消息</a-select-option>
          <a-select-option value="ai">AI 消息</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="应用 ID">
        <a-input
          v-model:value="searchForm.appId"
          placeholder="输入应用 ID"
          allow-clear
          style="width: 220px"
          @input="sanitizeDigits('appId')"
        />
      </a-form-item>
      <a-form-item label="用户 ID">
        <a-input
          v-model:value="searchForm.userId"
          placeholder="输入用户 ID"
          allow-clear
          style="width: 220px"
          @input="sanitizeDigits('userId')"
        />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" html-type="submit">搜索</a-button>
      </a-form-item>
    </a-form>
    <a-divider />

    <!-- 对话历史表格 -->
    <a-table
      :columns="columns"
      :data-source="data"
      :pagination="pagination"
      @change="doTableChange"
      :scroll="{ x: 1200 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'message'">
          <a-tooltip :title="record.message" placement="topLeft">
            <div class="message-text">{{ record.message }}</div>
          </a-tooltip>
        </template>
        <template v-else-if="column.dataIndex === 'messageType'">
          <a-tag :color="record.messageType === 'user' ? 'blue' : 'green'">
            {{ record.messageType === 'user' ? '用户消息' : 'AI 消息' }}
          </a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'createTime'">
          {{ formatTime(record.createTime) }}
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button type="primary" size="small" @click="viewAppChat(record.appId)">
            查看对话
          </a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { listAllChatHistoryByPageForAdmin } from '@/api/chatHistoryController'
import { formatTime } from '@/utils/time'

const router = useRouter()

// 表格列定义
const columns = [
  {
    title: 'ID',
    dataIndex: 'id',
    width: 100,
    fixed: 'left',
  },
  {
    title: '消息内容',
    dataIndex: 'message',
    width: 360,
  },
  {
    title: '消息类型',
    dataIndex: 'messageType',
    width: 110,
  },
  {
    title: '应用 ID',
    dataIndex: 'appId',
    width: 160,
  },
  {
    title: '用户 ID',
    dataIndex: 'userId',
    width: 160,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    width: 170,
  },
  {
    title: '操作',
    key: 'action',
    width: 120,
    fixed: 'right',
  },
]

// 表格数据
const data = ref<API.ChatHistory[]>([])
const total = ref(0)

// 搜索表单：appId / userId 用字符串保存，避免雪花 ID（约 4×10^17）
// 落进 JS number 时超过 Number.MAX_SAFE_INTEGER (2^53-1≈9×10^15) 被四舍五入而丢精度。
// 提交时字符串原样透传给后端，Jackson 会按 Long 解析数字字符串。
interface ChatSearchForm {
  message?: string
  messageType?: string
  appId?: string
  userId?: string
}
const searchForm = reactive<ChatSearchForm>({})

// 分页状态独立维护，避免与查询字段耦合
const pageNum = ref(1)
const pageSize = ref(10)

// 输入框只允许数字：粘贴或输入到非数字时实时清洗
const sanitizeDigits = (field: 'appId' | 'userId') => {
  const raw = searchForm[field]
  if (raw == null) return
  const cleaned = raw.replace(/\D/g, '')
  if (cleaned !== raw) {
    searchForm[field] = cleaned
  }
}

// 拉取对话历史列表
const fetchData = async () => {
  try {
    // typings 里 appId/userId 是 number，这里需要把字符串透传，靠类型断言绕过编译期检查；
    // axios 序列化 JSON 时会原样保留字符串，后端 Jackson 解析 Long 时兼容字符串数字。
    const payload = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      message: searchForm.message?.trim() || undefined,
      messageType: searchForm.messageType || undefined,
      appId: searchForm.appId?.trim() || undefined,
      userId: searchForm.userId?.trim() || undefined,
    } as unknown as API.ChatHistoryQueryRequest

    const res = await listAllChatHistoryByPageForAdmin(payload)
    if (res.data.data) {
      data.value = res.data.data.records ?? []
      total.value = res.data.data.totalRow ?? 0
    } else {
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    console.error('获取数据失败：', error)
    message.error('获取数据失败')
  }
}

// 首次进入页面拉一次数据
onMounted(() => {
  fetchData()
})

// 分页配置
const pagination = computed(() => ({
  current: pageNum.value,
  pageSize: pageSize.value,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

// 表格分页变化
const doTableChange = (page: { current: number; pageSize: number }) => {
  pageNum.value = page.current
  pageSize.value = page.pageSize
  fetchData()
}

// 搜索（重置到第一页）
const doSearch = () => {
  pageNum.value = 1
  fetchData()
}

// 查看某条记录所属应用的完整对话
const viewAppChat = (appId: number | undefined) => {
  if (appId) {
    router.push(`/app/chat/${appId}`)
  }
}
</script>

<style scoped>
#chatManagePage {
  padding: 24px;
  background: #fff;
  margin: 16px;
  border: 1px solid #e5e5e5;
  border-radius: 12px;
}

.message-text {
  max-width: 360px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #202123;
}

:deep(.ant-table-tbody > tr > td) {
  vertical-align: middle;
}
</style>
