import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getLoginUser } from '@/api/userController'

/**
 * 登录用户全局状态
 */
export const useLoginUserStore = defineStore('loginUser', () => {
  // 默认未登录
  const loginUser = ref<API.LoginUserVO>({
    userName: '未登录',
  })

  // 远程拉取一次当前登录用户信息
  async function fetchLoginUser() {
    const res = await getLoginUser()
    if (res.data.code === 0 && res.data.data) {
      loginUser.value = res.data.data
    }
  }

  // 直接覆盖登录态（用于退出登录等场景）
  function setLoginUser(newLoginUser: API.LoginUserVO) {
    loginUser.value = newLoginUser
  }

  return { loginUser, fetchLoginUser, setLoginUser }
})
