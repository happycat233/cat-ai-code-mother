<template>
  <a-layout :class="['basic-layout', { 'basic-layout--chat': isChatRoute }]">
    <!-- 顶部导航栏 -->
    <GlobalHeader />
    <!-- 主要内容区域 -->
    <a-layout-content class="main-content">
      <router-view />
    </a-layout-content>
    <!-- 底部版权信息 -->
    <GlobalFooter />
  </a-layout>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalFooter from '@/components/GlobalFooter.vue'

const route = useRoute()
const isChatRoute = computed(() => route.path.startsWith('/app/chat/'))
</script>

<style scoped>
.basic-layout {
  background: none;
  /* 让整体至少占满视口高度，且把 content 改成 flex 子项可拉伸 */
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* 对话页：锁定整页为视口高度，避免文档级滚动；左右栏各自内部滚动 */
.basic-layout--chat {
  height: 100vh;
  max-height: 100vh;
  overflow: hidden;
}

.basic-layout--chat .main-content {
  overflow: hidden;
}

/* 对话页去掉 footer 的上边距，避免与 100vh 锁高叠加后挤掉主内容 */
.basic-layout--chat :deep(.footer) {
  margin-top: 0;
}

.main-content {
  width: 100%;
  padding: 0;
  background: none;
  margin: 0;
  /* 让需要"占满 header 与 footer 之间"的页面（如 AppChatPage）能用 flex: 1 撑满 */
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}
</style>
