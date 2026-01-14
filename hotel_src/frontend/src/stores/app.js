/**
 * 应用全局状态管理
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAppStore = defineStore('app', () => {
  // 侧边栏折叠状态
  const sidebarCollapsed = ref(false)
  
  // 加载状态
  const loading = ref(false)
  
  // 当前激活的菜单
  const activeMenu = ref('dashboard')

  // Actions
  
  /**
   * 切换侧边栏
   */
  const toggleSidebar = () => {
    sidebarCollapsed.value = !sidebarCollapsed.value
  }

  /**
   * 设置加载状态
   */
  const setLoading = (status) => {
    loading.value = status
  }

  /**
   * 设置当前激活菜单
   */
  const setActiveMenu = (menu) => {
    activeMenu.value = menu
  }

  return {
    sidebarCollapsed,
    loading,
    activeMenu,
    toggleSidebar,
    setLoading,
    setActiveMenu
  }
})
