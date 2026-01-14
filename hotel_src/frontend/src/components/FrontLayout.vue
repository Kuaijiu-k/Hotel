<template>
  <div class="front-layout">
    <!-- 顶部导航栏 -->
    <header class="front-header">
      <div class="header-container">
        <div class="logo">
          <el-icon :size="28"><House /></el-icon>
          <span>民宿预订</span>
        </div>
        
        <nav class="nav-menu">
          <router-link to="/home" class="nav-item">首页</router-link>
          <router-link to="/my-orders" class="nav-item">我的订单</router-link>
          <router-link to="/my-favorites" class="nav-item">我的收藏</router-link>
          <router-link to="/my-reviews" class="nav-item">我的评论</router-link>
        </nav>
        
        <div class="user-actions">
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
          
          <!-- AI客服入口 -->
          <el-popover
            ref="aiChatPopover"
            placement="bottom"
            :width="400"
            trigger="click"
            popper-class="ai-chat-popover"
            v-model="aiChatVisible"
          >
            <template #reference>
              <el-icon class="ai-service-icon" :size="20" style="cursor: pointer;">
                <ChatDotRound />
              </el-icon>
            </template>
            
            <div class="ai-chat-container">
              <AiChatWindow @close="handleAiChatClose" />
            </div>
          </el-popover>
          
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-info-btn">
              <el-avatar :size="36" :src="userStore.userInfo.avatar" @error="handleAvatarError">
                <template #default>
                  {{ userStore.userInfo.username?.charAt(0).toUpperCase() }}
                </template>
              </el-avatar>
              <span class="username">{{ userStore.userInfo.username }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 主体内容 -->
    <main class="front-main">
      <router-view />
    </main>

    <!-- 底部 -->
    <footer class="front-footer">
      <div class="footer-container">
        <p>&copy; 2025 民宿预订平台. All rights reserved.</p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElPopover } from 'element-plus'
import { House, ArrowDown, Bell, ChatDotRound } from '@element-plus/icons-vue'
import { getUnreadCount, getNotifications, markAsRead, markAllAsRead } from '@/api/notification'
import AiChatWindow from '@/components/AiChatWindow.vue'

const router = useRouter()
const userStore = useUserStore()

// AI客服相关状态
const aiChatVisible = ref(false)
const aiChatPopover = ref(null)

// 通知相关状态
const unreadCount = ref(0)
const notifications = ref([])
const notificationLoading = ref(false)
let pollingTimer = null

// 处理AI客服关闭
const handleAiChatClose = () => {
  aiChatVisible.value = false
  // 如果有popover引用，调用hide方法
  if (aiChatPopover.value) {
    aiChatPopover.value.hide()
  }
}

// 处理下拉菜单命令
const handleCommand = (command) => {
  if (command === 'logout') {
    userStore.logout()
  } else if (command === 'profile') {
    router.push({ name: 'user-profile' })
  }
}

// 头像加载失败处理
const handleAvatarError = () => {
  return true // 返回true使用默认插槽内容（用户名首字母）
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
  
  // 根据通知类型跳转
  if (notification.orderId) {
    // 如果是评论提示，跳转到评论界面
    if (notification.type === 'review_reminder') {
      router.push(`/my-orders/${notification.orderId}/review`)
    } else {
      // 其他通知跳转到订单详情
      router.push(`/my-orders/${notification.orderId}`)
    }
  }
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
.front-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f5f5;
}

/* 头部样式 */
.front-header {
  background: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  position: sticky;
  top: 0;
  z-index: 1000;
}

.header-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 24px;
  font-weight: bold;
  color: #6D6A85;
  cursor: pointer;
}

.nav-menu {
  display: flex;
  gap: 30px;
  flex: 1;
  justify-content: flex-end;
  margin-right: 30px;
}

.nav-item {
  font-size: 16px;
  color: #606266;
  text-decoration: none;
  padding: 8px 16px;
  border-radius: 4px;
  transition: all 0.3s;
}

.nav-item:hover,
.nav-item.router-link-active {
  color: #6D6A85;
  background-color: rgba(109, 106, 133, 0.1);
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 15px;
}

/* AI客服样式 */
.ai-service-badge {
  cursor: pointer;
}

.ai-service-icon {
  color: #606266;
  transition: color 0.3s;
}

.ai-service-icon:hover {
  color: #6D6A85;
}

.ai-chat-container {
  width: 400px;
  height: 600px;
  overflow: hidden;
}

/* 通知样式 */
.notification-badge {
  cursor: pointer;
  margin-right: 10px;
}

.notification-icon {
  color: #606266;
  transition: color 0.3s;
}

.notification-icon:hover {
  color: #6D6A85;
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

.user-info-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 20px;
  transition: background-color 0.3s;
}

.user-info-btn:hover {
  background-color: #f5f7fa;
}

.username {
  font-size: 14px;
  color: #303133;
}

/* 主体内容 */
.front-main {
  flex: 1;
  max-width: 1400px;
  width: 100%;
  margin: 0 auto;
  padding: 20px;
  overflow: visible;
}

/* 底部样式 */
.front-footer {
  background: white;
  border-top: 1px solid #e4e7ed;
  flex-shrink: 0;
}

.footer-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 20px;
  text-align: center;
  color: #909399;
}
</style>
