<template>
  <el-dialog
    v-model="visible"
    title="回复评论"
    width="600px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="reply-review-container" v-loading="loading">
      <!-- 用户评论信息 -->
      <div class="review-info">
        <div class="review-header">
          <el-avatar :size="48" :src="review.userAvatar">
            {{ review.userName?.charAt(0) || 'U' }}
          </el-avatar>
          <div class="user-info">
            <div class="user-name">{{ review.userName || '用户' }}</div>
            <div class="review-time">{{ formatDate(review.createdAt) }}</div>
          </div>
          <el-rate 
            :model-value="(review.overallRating || review.rating || 0) / 2" 
            disabled 
            size="small"
          />
        </div>
        
        <!-- 评论内容 -->
        <div class="review-content">
          {{ review.comment || review.content || '暂无评论内容' }}
        </div>
        
        <!-- 评论图片 -->
        <div v-if="reviewImages.length > 0" class="review-images">
          <el-image
            v-for="(img, idx) in reviewImages"
            :key="idx"
            :src="img"
            fit="cover"
            class="review-img"
            :preview-src-list="reviewImages"
          />
        </div>
      </div>

      <el-divider />

      <!-- 房东回复区域 -->
      <div class="reply-section">
        <div class="section-title">
          <el-icon><ChatLineSquare /></el-icon>
          <span>回复评论</span>
        </div>
        
        <!-- 已有回复展示 -->
        <div v-if="review.replyContent" class="existing-reply">
          <div class="reply-label">已回复内容：</div>
          <div class="reply-text">{{ review.replyContent }}</div>
          <div class="reply-time-text">
            回复时间：{{ formatDate(review.replyTime) }}
          </div>
        </div>

        <!-- 回复输入框 -->
        <el-input
          v-model="replyContent"
          type="textarea"
          :rows="4"
          :placeholder="review.replyContent ? '修改您的回复...' : '请输入您的回复...'"
          maxlength="500"
          show-word-limit
        />
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">关闭</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">
        {{ review.replyContent ? '修改回复' : '提交回复' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatLineSquare } from '@element-plus/icons-vue'
import { replyReview } from '@/api/review'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  reviewId: {
    type: [Number, String],
    default: null
  },
  reviewData: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const submitting = ref(false)
const replyContent = ref('')
const review = ref({})

// 解析评论图片
const reviewImages = computed(() => {
  if (!review.value.images) return []
  try {
    const images = typeof review.value.images === 'string' 
      ? JSON.parse(review.value.images) 
      : review.value.images
    return Array.isArray(images) ? images : []
  } catch (e) {
    return []
  }
})

// 监听弹窗打开
watch(() => props.modelValue, (val) => {
  if (val) {
    review.value = { ...props.reviewData }
    replyContent.value = props.reviewData.replyContent || ''
  }
})

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 提交回复
const handleSubmit = async () => {
  if (!replyContent.value.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  try {
    submitting.value = true
    const res = await replyReview(props.reviewId, replyContent.value)
    if (res.code === 200) {
      ElMessage.success('回复成功')
      emit('success')
      handleClose()
    } else {
      ElMessage.error(res.message || '回复失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '回复失败')
  } finally {
    submitting.value = false
  }
}

// 关闭弹窗
const handleClose = () => {
  visible.value = false
  replyContent.value = ''
  review.value = {}
}
</script>

<style scoped>
.reply-review-container {
  padding: 10px;
}

.review-info {
  background: #f9f9fb;
  border-radius: 12px;
  padding: 20px;
}

.review-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.user-info {
  flex: 1;
}

.user-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.review-time {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.review-content {
  font-size: 15px;
  line-height: 1.8;
  color: #606266;
  word-break: break-word;
}

.review-images {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.review-img {
  width: 100px;
  height: 100px;
  border-radius: 8px;
  cursor: pointer;
  object-fit: cover;
}

.reply-section {
  margin-top: 16px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}

.section-title .el-icon {
  color: #409eff;
}

.existing-reply {
  background: #e8e4f0;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border-left: 3px solid #a89bc2;
}

.reply-label {
  font-size: 12px;
  color: #8b7fa8;
  margin-bottom: 6px;
  font-weight: 500;
}

.reply-text {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
}

.reply-time-text {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

:deep(.el-textarea__inner) {
  border-radius: 8px;
}
</style>
