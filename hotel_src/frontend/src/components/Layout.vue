<template>
  <div class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="sidebarWidth" class="layout-sidebar">
      <div class="sidebar-logo">
        <h2>{{ appStore.sidebarCollapsed ? '民宿' : '民宿管理系统' }}</h2>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="appStore.sidebarCollapsed"
        :collapse-transition="false"
        router
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页看板</template>
        </el-menu-item>
        
        <!-- 管理员菜单 -->
        <el-menu-item v-if="isAdmin" index="/users">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
        
        <!-- 管理员看到民宿管理，房东看到房源管理 -->
        <el-menu-item v-if="isAdmin" index="/property-management">
          <el-icon><OfficeBuilding /></el-icon>
          <template #title>民宿管理</template>
        </el-menu-item>
        
        <el-menu-item v-if="!isAdmin" index="/properties">
          <el-icon><OfficeBuilding /></el-icon>
          <template #title>房源管理</template>
        </el-menu-item>
        
        <!-- 管理员和房东的订单管理分开 -->
        <el-menu-item v-if="isAdmin" index="/orders">
          <el-icon><List /></el-icon>
          <template #title>订单管理</template>
        </el-menu-item>
        
        <el-menu-item v-if="!isAdmin" index="/landlord-orders">
          <el-icon><List /></el-icon>
          <template #title>订单管理</template>
        </el-menu-item>

        <!-- 管理员菜单：评论审核 -->
        <el-menu-item v-if="isAdmin" index="/review-audit">
          <el-icon><ChatDotRound /></el-icon>
          <template #title>评论审核</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 主内容区 -->
    <el-container :class="['layout-main', { collapsed: appStore.sidebarCollapsed }]">
      <!-- 顶部导航 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="toggle-sidebar" @click="toggleSidebar">
            <Fold v-if="!appStore.sidebarCollapsed" />
            <Expand v-else />
          </el-icon>
        </div>
        
        <div class="header-right">
          <!-- 通知图标 -->
          <el-popover
            placement="bottom"
            :width="380"
            trigger="click"
            popper-class="notification-popover"
          >
            <template #reference>
              <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="notification-badge">
                <el-icon class="notification-icon" :size="20">
                  <Bell />
                </el-icon>
              </el-badge>
            </template>
            
            <div class="notification-container">
              <div class="notification-header">
                <span>通知中心</span>
                <el-button v-if="unreadCount > 0" link type="primary" size="small" @click="handleMarkAllRead">
                  全部已读
                </el-button>
              </div>
              
              <div class="notification-list" v-loading="notificationLoading">
                <div v-if="notifications.length === 0" class="empty-notification">
                  <el-empty description="暂无通知" :image-size="60" />
                </div>
                
                <div
                  v-for="notification in notifications"
                  :key="notification.id"
                  :class="['notification-item', { unread: notification.isRead === 0 }]"
                  @click="handleNotificationClick(notification)"
                >
                  <div class="notification-content">
                    <div class="notification-message">{{ notification.message }}</div>
                    <div class="notification-time">{{ formatTime(notification.createdAt) }}</div>
                  </div>
                  <div v-if="notification.isRead === 0" class="unread-dot"></div>
                </div>
              </div>
            </div>
          </el-popover>
          
          <el-dropdown @command="handleCommand">
            <span class="user-dropdown">
              <el-avatar :size="32" :src="userStore.userInfo.avatar || defaultAvatar" />
              <span class="username">{{ userStore.userInfo.name || userStore.userInfo.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="settings">设置</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区域 -->
      <el-main class="layout-content">
        <router-view />
      </el-main>
    </el-container>

    <!-- 回复评论弹窗 -->
    <ReplyReviewDialog
      v-model="replyDialogVisible"
      :review-id="currentReviewId"
      :review-data="currentReviewData"
      @success="handleReplySuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  HomeFilled,
  User,
  OfficeBuilding,
  List,
  Fold,
  Expand,
  ArrowDown,
  Bell,
  ChatDotRound
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { getUnreadCount, getNotifications, markAsRead, markAllAsRead } from '@/api/notification'
import { getReviewByOrderId } from '@/api/review'
import ReplyReviewDialog from '@/components/ReplyReviewDialog.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const appStore = useAppStore()

const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

// 通知相关状态
const unreadCount = ref(0)
const notifications = ref([])
const notificationLoading = ref(false)
let pollingTimer = null

// 回复评论弹窗状态
const replyDialogVisible = ref(false)
const currentReviewId = ref(null)
const currentReviewData = ref({})

// 是否为管理员
const isAdmin = computed(() => {
  return userStore.userInfo.role === 1
})

// 侧边栏宽度
const sidebarWidth = computed(() => {
  return appStore.sidebarCollapsed ? '64px' : '200px'
})

// 当前激活菜单
const activeMenu = computed(() => route.path)

// 切换侧边栏
const toggleSidebar = () => {
  appStore.toggleSidebar()
}

// 处理下拉菜单命令
const handleCommand = (command) => {
  switch (command) {
    case 'profile':
      // 跳转到个人中心
      router.push('/profile')
      break
    case 'settings':
      // 跳转到设置页面
      ElMessageBox.alert('设置功能开发中...', '提示')
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    router.push('/login')
  }).catch(() => {})
}

// 获取未读通知数量
const fetchUnreadCount = async () => {
  try {
    const res = await getUnreadCount()
    if (res.code === 200) {
      unreadCount.value = res.data || 0
    }
  } catch (error) {
    // 静默失败
  }
}

// 获取通知列表
const fetchNotifications = async () => {
  notificationLoading.value = true
  try {
    const res = await getNotifications(20)
    if (res.code === 200) {
      notifications.value = res.data.notifications || []
      unreadCount.value = res.data.unreadCount || 0
    }
  } catch (error) {
    ElMessage.error('获取通知失败')
  } finally {
    notificationLoading.value = false
  }
}

// 点击通知
const handleNotificationClick = async (notification) => {
  // 标记为已读
  if (notification.isRead === 0) {
    try {
      await markAsRead(notification.id)
      notification.isRead = 1
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch (error) {
      // 忽略错误
    }
  }
  
  // 根据通知类型处理（后端字段名为type）
  if ((notification.type === 'NEW_REVIEW' || notification.type === 'REVIEW_UPDATED') && notification.orderId) {
    // 新评论/评论修改通知：打开回复弹窗
    try {
      const res = await getReviewByOrderId(notification.orderId)
      if (res.code === 200 && res.data) {
        currentReviewData.value = res.data
        currentReviewId.value = res.data.id
        replyDialogVisible.value = true
      } else {
        ElMessage.warning('评论不存在或已被删除')
      }
    } catch (error) {
      ElMessage.error('获取评论详情失败')
    }
  } else if (notification.type === 'REVIEW_DELETED') {
    // 评论删除通知：仅提示，不跳转
    ElMessage.info('用户已删除该评论')
  } else if (notification.orderId) {
    // 其他通知：跳转到订单详情
    router.push(`/orders/${notification.orderId}`)
  }
}

// 回复成功回调
const handleReplySuccess = () => {
  fetchNotifications()
}

// 全部已读
const handleMarkAllRead = async () => {
  try {
    const res = await markAllAsRead()
    if (res.code === 200) {
      ElMessage.success('已全部标记为已读')
      notifications.value.forEach(n => n.isRead = 1)
      unreadCount.value = 0
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 格式化时间
const formatTime = (dateTime) => {
  if (!dateTime) return ''
  const date = new Date(dateTime)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  
  return date.toLocaleDateString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 启动轮询
const startPolling = () => {
  fetchUnreadCount()
  fetchNotifications()
  
  // 每30秒轮询一次
  pollingTimer = setInterval(() => {
    fetchUnreadCount()
  }, 30000)
}

// 停止轮询
const stopPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
  }
}

onMounted(() => {
  startPolling()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.layout-container {
  display: flex;
  min-height: 100vh;
}

.layout-sidebar {
  background-color: #304156;
  color: #fff;
  transition: width 0.3s;
  overflow-x: hidden;
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  z-index: 1000;
}

.sidebar-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 60px;
  background-color: #2b3a4a;
}

.sidebar-logo h2 {
  margin: 0;
  font-size: 18px;
  color: #fff;
  white-space: nowrap;
  overflow: hidden;
}

.layout-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  margin-left: 200px;
  transition: margin-left 0.3s;
}

.layout-main.collapsed {
  margin-left: 64px;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  position: sticky;
  top: 0;
  z-index: 999;
  height: 60px;
}

.header-left {
  display: flex;
  align-items: center;
}

.toggle-sidebar {
  font-size: 20px;
  cursor: pointer;
  transition: color 0.3s;
}

.toggle-sidebar:hover {
  color: #409eff;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

/* 通知样式 */
.notification-badge {
  cursor: pointer;
}

.notification-icon {
  color: #606266;
  transition: color 0.3s;
}

.notification-icon:hover {
  color: #409eff;
}

.notification-container {
  max-height: 500px;
  display: flex;
  flex-direction: column;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  font-weight: 600;
  font-size: 16px;
}

.notification-list {
  max-height: 400px;
  overflow-y: auto;
}

.empty-notification {
  padding: 20px;
}

.notification-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: background-color 0.3s;
  position: relative;
}

.notification-item:hover {
  background-color: #f5f7fa;
}

.notification-item.unread {
  background-color: #ecf5ff;
}

.notification-content {
  flex: 1;
}

.notification-message {
  font-size: 14px;
  color: #303133;
  margin-bottom: 4px;
  line-height: 1.5;
}

.notification-time {
  font-size: 12px;
  color: #909399;
}

.unread-dot {
  width: 8px;
  height: 8px;
  background-color: #f56c6c;
  border-radius: 50%;
  flex-shrink: 0;
  margin-left: 8px;
}

.user-dropdown {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.user-dropdown:hover {
  background-color: #f5f5f5;
}

.username {
  margin: 0 8px;
  font-size: 14px;
}

.layout-content {
  flex: 1;
  background-color: #f0f2f5;
  min-height: calc(100vh - 60px);
}

/* Element Plus 菜单样式覆盖 */
:deep(.el-menu) {
  border-right: none;
  background-color: #304156;
}

:deep(.el-menu-item) {
  color: #bfcbd9;
}

:deep(.el-menu-item:hover),
:deep(.el-menu-item.is-active) {
  background-color: #263445 !important;
  color: #409eff;
}

:deep(.el-menu-item .el-icon) {
  color: inherit;
}
</style>
