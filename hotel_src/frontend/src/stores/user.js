/**
 * 用户状态管理
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import router from '@/router'
import * as authApi from '@/api/auth'
import { ElMessage } from 'element-plus'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))
  // 登录状态需要同时有token和userInfo.id才算已登录
  const isLoggedIn = ref(!!(token.value && userInfo.value && userInfo.value.id))
  const loading = ref(false)

  /**
   * 检查登录状态
   */
  const checkLoginStatus = () => {
    const storedToken = localStorage.getItem('token')
    const storedUserInfo = localStorage.getItem('userInfo')
    
    if (storedToken && storedUserInfo) {
      try {
        const parsedUserInfo = JSON.parse(storedUserInfo)
        if (parsedUserInfo && parsedUserInfo.id) {
          token.value = storedToken
          userInfo.value = parsedUserInfo
          isLoggedIn.value = true
          return true
        }
      } catch (e) {
        console.error('Parse userInfo error:', e)
      }
    }
    
    // 无效登录状态，清除数据
    clearLoginData()
    return false
  }

  /**
   * 清除登录数据
   */
  const clearLoginData = () => {
    token.value = ''
    userInfo.value = {}
    isLoggedIn.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  // Actions
  
  /**
   * 登录
   */
  const login = async (loginForm) => {
    loading.value = true
    try {
      const res = await authApi.login(loginForm)
      
      if (res.code === 200 || res.token) {
        // 保存token和用户信息
        token.value = res.token || res.data?.token
        userInfo.value = res.user || res.data?.user || {}
        isLoggedIn.value = true
        
        // 保存到localStorage
        localStorage.setItem('token', token.value)
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        
        ElMessage.success('登录成功')
        return true
      } else {
        ElMessage.error(res.message || '登录失败')
        return false
      }
    } catch (error) {
      console.error('Login error:', error)
      ElMessage.error(error.message || '登录失败，请稍后重试')
      return false
    } finally {
      loading.value = false
    }
  }

  /**
   * 注册
   */
  const register = async (registerForm) => {
    loading.value = true
    try {
      const res = await authApi.register(registerForm)
      
      if (res.code === 200 || res.success) {
        ElMessage.success('注册成功，请登录')
        return true
      } else {
        ElMessage.error(res.message || '注册失败')
        return false
      }
    } catch (error) {
      console.error('Register error:', error)
      ElMessage.error(error.message || '注册失败，请稍后重试')
      return false
    } finally {
      loading.value = false
    }
  }

  /**
   * 获取用户信息
   */
  const getUserProfile = async () => {
    loading.value = true
    try {
      const res = await authApi.getUserInfo()
      
      if (res.code === 200 || res.data) {
        userInfo.value = res.data || res.user
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        return true
      }
      return false
    } catch (error) {
      console.error('Get user profile error:', error)
      return false
    } finally {
      loading.value = false
    }
  }

  /**
   * 登出
   */
  const logout = async () => {
    try {
      // 清除本地数据
      clearLoginData()
      
      ElMessage.success('已退出登录')
      
      // 跳转到登录页
      router.push('/login')
    } catch (error) {
      console.error('Logout error:', error)
    }
  }

  /**
   * 更新用户信息
   */
  const updateUserInfo = (info) => {
    userInfo.value = { ...userInfo.value, ...info }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    loading,
    login,
    register,
    logout,
    getUserProfile,
    updateUserInfo,
    checkLoginStatus,
    clearLoginData
  }
})
