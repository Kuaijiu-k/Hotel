<template>
  <div class="ai-chat-window">
    <!-- 聊天窗口头部 -->
    <div class="chat-header">
      <div class="header-content">
        <el-icon class="robot-icon">
          <ChatDotRound />
        </el-icon>
        <span class="header-title">智能客服</span>
        <el-button 
          class="close-btn" 
          type="danger" 
          size="small" 
          @click="closeChat"
          :icon="Close"
        />
      </div>
    </div>

    <!-- 聊天内容区域 -->
    <div class="chat-content">
      <el-scrollbar ref="scrollbarRef" class="scrollbar">
        <div class="messages-container">
          <!-- 欢迎消息 -->
          <div class="message-item welcome-message">
            <div class="message-avatar">
              <el-icon class="robot-icon">
                <ChatLineRound />
              </el-icon>
            </div>
            <div class="message-content">
              <div class="message-bubble ai-bubble">
                <p>您好！我是民宿：山居的智能客服，有什么可以帮助您的吗？</p>
              </div>
            </div>
          </div>

          <!-- 历史消息列表 -->
          <div 
            v-for="(message, index) in messages" 
            :key="index" 
            :class="[
              'message-item', 
              message.role === 'user' ? 'user-message' : 'ai-message',
              message.isTyping ? 'is-typing' : ''
            ]"
          >
            <div class="message-avatar">
              <el-icon v-if="message.role === 'user'" class="user-icon">
                <User />
              </el-icon>
              <el-icon v-else class="robot-icon">
                <ChatLineRound />
              </el-icon>
            </div>
            <div class="message-content">
              <div 
                :class="[
                  'message-bubble', 
                  message.role === 'user' ? 'user-bubble' : 'ai-bubble'
                ]"
              >
                <p>{{ message.content }}</p>
              </div>
              <div class="message-time">
                {{ formatTime(message.timestamp) }}
              </div>
            </div>
          </div>

          <!-- 加载状态 -->
          <div v-if="loading" class="message-item ai-message">
            <div class="message-avatar">
              <el-icon class="robot-icon">
                <ChatLineRound />
              </el-icon>
            </div>
            <div class="message-content">
              <div class="message-bubble ai-bubble loading-bubble">
                <div class="loading-dots">
                  <span></span>
                  <span></span>
                  <span></span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-scrollbar>
    </div>

    <!-- 输入区域 -->
    <div class="chat-input">
      <el-input
        v-model="inputMessage"
        placeholder="请输入您的问题..."
        :disabled="loading"
        @keyup.enter="handleSend"
        size="large"
        class="message-input"
      >
        <template #append>
          <el-button 
            :disabled="!inputMessage.trim() || loading"
            @click="handleSend"
            type="primary"
            :loading="loading"
          >
            发送
          </el-button>
        </template>
      </el-input>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, ChatLineRound, User, Close } from '@element-plus/icons-vue'
import { aiChat } from '@/api/chat'

// 定义emit
const emit = defineEmits(['close'])

// 响应式数据
const messages = ref([])
const inputMessage = ref('')
const loading = ref(false)
const scrollbarRef = ref(null)

// 格式化时间
const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  const hours = date.getHours().toString().padStart(2, '0')
  const minutes = date.getMinutes().toString().padStart(2, '0')
  return `${hours}:${minutes}`
}

// 发送消息
const handleSend = async () => {
  if (!inputMessage.value.trim()) {
    ElMessage.warning('请输入您的问题')
    return
  }

  const userMessage = {
    role: 'user',
    content: inputMessage.value.trim(),
    timestamp: new Date().getTime()
  }

  messages.value.push(userMessage)
  const sentMessage = inputMessage.value
  inputMessage.value = ''
  
  await nextTick()
  scrollToBottom()

  loading.value = true

  try {
    const response = await aiChat({ message: sentMessage })
    
    if (response.code === 200 && response.data.success) {
      const fullReply = response.data.reply
      
      // 1. 创建一个空的 AI 消息占位
      const aiMessage = {
        role: 'ai',
        content: '', // 初始为空
        timestamp: new Date().getTime(),
        isTyping: true // 标记正在打字
      }
      messages.value.push(aiMessage)
      
      // 2. 打字机实现
      let index = 0
      const timer = setInterval(() => {
        if (index < fullReply.length) {
          // 逐字添加
          messages.value[messages.value.length - 1].content += fullReply.charAt(index)
          index++
          scrollToBottom() // 字符增加时保持滚动到底部
        } else {
          clearInterval(timer)
          // 移除打字状态标记
          messages.value[messages.value.length - 1].isTyping = false
        }
      }, 30) // 30ms 一个字，速度适中

    } else {
      const aiMessage = {
        role: 'ai',
        content: response.msg || 'AI服务暂时不可用，请稍后重试',
        timestamp: new Date().getTime()
      }
      messages.value.push(aiMessage)
    }
  } catch (error) {
    console.error('发送消息失败:', error)
    const aiMessage = {
      role: 'ai',
      content: '网络请求失败，请检查网络连接后重试',
      timestamp: new Date().getTime()
    }
    messages.value.push(aiMessage)
  } finally {
    loading.value = false
  }
}

// 滚动到底部
const scrollToBottom = () => {
  if (scrollbarRef.value) {
    const scrollHeight = scrollbarRef.value.wrapRef.scrollHeight
    scrollbarRef.value.setScrollTop(scrollHeight)
  }
}

// 关闭聊天窗口
const closeChat = () => {
  emit('close')
}



onMounted(() => {
  // 初始化时滚动到底部
  nextTick(() => {
    scrollToBottom()
  })
})
</script>

<style scoped>

/* 莫兰蒂紫色系变量 */
:root {
  --morandi-purple-dark: #7E747E;
  --morandi-purple-main: #9A86A4;
  --morandi-purple-light: #B1B1D8;
  --morandi-bg: #F3F2F5;
  --morandi-user-bubble: #A299AD;
}

.ai-chat-window {
  width: 380px; /* 调整宽度以适应更多内容 */
  height: 580px; /* 调整高度以适应屏幕 */
  border-radius: 16px; /* 适中的圆角 */
  overflow: hidden;
  display: flex;
  flex-direction: column;
  box-shadow: 
    0 10px 25px -5px rgba(0, 0, 0, 0.05),
    0 20px 48px -10px rgba(154, 134, 164, 0.15);
  background: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.8);
  transition: all 0.3s ease;
}

.chat-header {
  background: #ffffff; /* 简约白底 */
  color: #4A4A4A;
  padding: 16px 20px; /* 调整内边距 */
  flex-shrink: 0;
  border-bottom: 1px solid #F0EFF2;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-content {
  display: flex;
  align-items: center;
  flex: 1;
}

.robot-icon {
  font-size: 20px;
  color: #9A86A4; /* 莫兰蒂紫点缀 */
  margin-right: 10px;
}

.header-title {
  font-size: 15px;
  font-weight: 600;
  color: #555;
  flex: 1;
}

.close-btn {
  border: none;
  background: #F5F5F7;
  color: #999;
  border-radius: 50%;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  margin-left: 10px;
}

.close-btn:hover {
  background: #FFE4E4;
  color: #F56C6C;
}

.chat-content {
  flex: 1;
  overflow: hidden;
  background: #F9F8FA; /* 淡淡的灰紫背景 */
}

.messages-container {
  padding: 16px; /* 调整内边距以适应更多消息 */
  height: 100%;
  overflow-y: auto;
}

.message-item {
  display: flex;
  margin-bottom: 18px; /* 增加消息间距 */
  align-items: flex-start;
  animation: fadeInUp 0.3s ease-out forwards;
}

.user-message {
  flex-direction: row-reverse;
}

.user-message .message-content {
  margin-right: 12px; /* 增加右边距，与头像保持距离 */
}

.ai-message .message-content {
  margin-left: 12px; /* 增加左边距，与头像保持距离 */
}

/* 气泡层次感优化 */
.message-bubble {
  padding: 10px 16px;
  max-width: 75%; /* 调整气泡宽度 */
  font-size: 13px; /* 调整字体大小 */
  line-height: 1.5;
  position: relative;
  word-wrap: break-word;
}

.ai-bubble {
  background: #ffffff;
  color: #333; /* 调整文字颜色使其更清晰 */
  border-radius: 4px 16px 16px 16px;
  box-shadow: 0 2px 8px rgba(154, 134, 164, 0.08);
}

.user-bubble {
  background: #9A86A4; /* 莫兰蒂主紫 */
  color: #ffffff;
  border-radius: 16px 4px 16px 16px;
  box-shadow: 0 2px 8px rgba(154, 134, 164, 0.2);
}

/* 欢迎语特殊样式 */
.welcome-message .message-bubble {
  background: #E8E4EB;
  color: #555; /* 调整文字颜色使其更清晰 */
  border: 1px dashed #B1B1D8;
  border-radius: 16px;
}

.message-avatar {
  width: 30px;
  height: 30px;
  background: #E8E4EB;
  border-radius: 8px; /* 这种圆角更有设计感 */
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0; /* 防止头像被压缩 */
  margin-right: 12px; /* 增加右边距，与气泡保持距离 */
}

.user-message .message-avatar {
  background: #B1B1D8;
  margin-left: 12px; /* 用户消息头像增加左边距 */
  margin-right: 0;
}

.message-avatar .robot-icon,
.message-avatar .user-icon {
  color: #666; /* 调整图标颜色使其更清晰 */
  font-size: 14px;
}

.message-time {
  font-size: 10px;
  color: #999; /* 调整时间颜色使其更清晰 */
  margin-top: 4px;
  text-align: right;
}

.user-message .message-time {
  text-align: left;
}

/* 输入框区域优化 */
.chat-input {
  padding: 16px 20px;
  background: #ffffff;
  border-top: 1px solid #F0EFF2;
}

.message-input {
  width: 100%;
}

:deep(.el-input__wrapper) {
  background-color: #F5F5F7 !important;
  box-shadow: none !important;
  border-radius: 20px !important;
  padding: 2px 12px !important;
  height: 40px !important;
}

:deep(.el-input-group__append) {
  background-color: transparent;
  border: none;
  padding: 0 5px;
}

:deep(.el-button--primary) {
  background: #9A86A4 !important;
  border: none !important;
  border-radius: 18px !important;
  height: 32px;
  padding: 0 16px;
  font-size: 13px;
  color: white !important; /* 设置字体为白色 */
}

:deep(.el-button--primary:hover) {
  background: #B1B1D8 !important;
  opacity: 0.9;
}

/* 加载动画点颜色调整 */
.loading-dots {
  display: flex;
  align-items: center;
  justify-content: center;
}

.loading-dots span {
  width: 6px;
  height: 6px;
  background: #B1B1D8;
  border-radius: 50%;
  margin: 0 2px;
  animation: loading-dot 1.4s infinite both;
}

.loading-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.loading-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes loading-dot {
  0%, 60%, 100% {
    transform: translateY(0);
  }
  30% {
    transform: translateY(-5px);
  }
}

/* 定义动画帧 */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 当 AI 正在输入时，显示一个淡紫色的小光标效果 */
.ai-message.is-typing .message-bubble::after {
  content: '|';
  display: inline-block;
  margin-left: 2px;
  color: #9A86A4;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

:deep(.el-scrollbar__bar.is-vertical) {
  width: 6px;
}

:deep(.el-scrollbar__thumb) {
  background: rgba(156, 163, 175, 0.5);
  border-radius: 3px;
}
</style>