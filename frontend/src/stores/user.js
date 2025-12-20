import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')
  const isLoggedIn = ref(!!token.value)

  // 登录
  const login = (userInfo) => {
    token.value = userInfo.token
    username.value = userInfo.username
    isLoggedIn.value = true

    // 如果选择记住我，保存到 localStorage
    if (userInfo.remember) {
      localStorage.setItem('token', userInfo.token)
      localStorage.setItem('username', userInfo.username)
    } else {
      sessionStorage.setItem('token', userInfo.token)
      sessionStorage.setItem('username', userInfo.username)
    }
  }

  // 登出
  const logout = () => {
    token.value = ''
    username.value = ''
    isLoggedIn.value = false

    // 清除存储
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('username')
  }

  // 初始化（从存储中恢复状态）
  const init = () => {
    const localToken = localStorage.getItem('token') || sessionStorage.getItem('token')
    const localUsername = localStorage.getItem('username') || sessionStorage.getItem('username')
    
    if (localToken && localUsername) {
      token.value = localToken
      username.value = localUsername
      isLoggedIn.value = true
    }
  }

  return {
    token,
    username,
    isLoggedIn,
    login,
    logout,
    init
  }
})

