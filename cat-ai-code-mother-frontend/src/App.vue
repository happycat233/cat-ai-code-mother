<script setup lang="ts">
import { theme as antTheme } from 'ant-design-vue'
import BasicLayout from '@/layouts/BasicLayout.vue'

// 全局主题配置（参考 ChatGPT 配色：青绿主色 + 深灰文字）
const themeConfig = {
  algorithm: antTheme.defaultAlgorithm,
  token: {
    colorPrimary: '#10a37f',
    colorLink: '#10a37f',
    colorLinkHover: '#0d8466',
    colorTextBase: '#202123',
    borderRadius: 6,
    fontFamily:
      "-apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', 'Helvetica Neue', Arial, sans-serif",
  },
}
</script>

<template>
  <a-config-provider :theme="themeConfig">
    <BasicLayout />
  </a-config-provider>
</template>

<style>
/* 全局样式 */
* {
  box-sizing: border-box;
}

body {
  margin: 0;
  padding: 0;
  font-family:
    -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', 'Oxygen', 'Ubuntu', 'Cantarell',
    'Fira Sans', 'Droid Sans', 'Helvetica Neue', sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  overflow-x: hidden;
}

html {
  overflow-x: hidden;
}
</style>
