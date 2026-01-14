<template>
  <div class="create-review-container">
    <el-page-header @back="goBack" title="返回">
      <template #content>
        <span class="page-title">写评论</span>
      </template>
    </el-page-header>

    <el-card v-if="order" class="review-card" style="margin-top: 20px">
      <!-- 订单信息 -->
      <el-divider content-position="left">订单信息</el-divider>
      <div class="order-info">
        <div class="property-image">
          <el-image
            v-if="order.propertyImages && order.propertyImages.length > 0"
            :src="order.propertyImages[0]"
            fit="cover"
            style="width: 120px; height: 120px; border-radius: 8px"
          />
          <el-icon v-else :size="60" style="color: #ccc">
            <Picture />
          </el-icon>
        </div>
        <div class="property-details">
          <h3>{{ order.propertyName || '房源' }}</h3>
          <p class="property-address">{{ order.propertyAddress || order.propertyCity || '' }}</p>
          <p class="order-info-text">
            <span>订单号：{{ order.orderNo }}</span>
            <span style="margin-left: 20px">入住日期：{{ formatDate(order.checkInDate) }} - {{ formatDate(order.checkOutDate) }}</span>
          </p>
        </div>
      </div>

      <!-- 评论表单 -->
      <el-divider content-position="left">评价内容</el-divider>
      <el-form
        ref="reviewFormRef"
        :model="reviewForm"
        :rules="reviewRules"
        label-width="120px"
      >
        <!-- 综合评分 -->
        <el-form-item label="综合评分" prop="overallRating" required>
          <div class="rating-item">
            <el-rate
              v-model="reviewForm.overallRating"
              :max="10"
              show-score
              score-template="{value} 分"
              :score-color="getScoreColor(reviewForm.overallRating)"
            />
            <span class="rating-hint">满分10分</span>
          </div>
        </el-form-item>

        <!-- 服务评分 -->
        <el-form-item label="服务评分" prop="serviceRating">
          <div class="rating-item">
            <el-rate
              v-model="reviewForm.serviceRating"
              :max="10"
              show-score
              score-template="{value} 分"
              :score-color="getScoreColor(reviewForm.serviceRating)"
            />
          </div>
        </el-form-item>

        <!-- 清洁评分 -->
        <el-form-item label="清洁评分" prop="cleanlinessRating">
          <div class="rating-item">
            <el-rate
              v-model="reviewForm.cleanlinessRating"
              :max="10"
              show-score
              score-template="{value} 分"
              :score-color="getScoreColor(reviewForm.cleanlinessRating)"
            />
          </div>
        </el-form-item>

        <!-- 设施评分 -->
        <el-form-item label="设施评分" prop="facilitiesRating">
          <div class="rating-item">
            <el-rate
              v-model="reviewForm.facilitiesRating"
              :max="10"
              show-score
              score-template="{value} 分"
              :score-color="getScoreColor(reviewForm.facilitiesRating)"
            />
          </div>
        </el-form-item>

        <!-- 位置评分 -->
        <el-form-item label="位置评分" prop="locationRating">
          <div class="rating-item">
            <el-rate
              v-model="reviewForm.locationRating"
              :max="10"
              show-score
              score-template="{value} 分"
              :score-color="getScoreColor(reviewForm.locationRating)"
            />
          </div>
        </el-form-item>

        <!-- 评论内容 -->
        <el-form-item label="评论内容" prop="comment">
          <el-input
            v-model="reviewForm.comment"
            type="textarea"
            :rows="6"
            placeholder="请分享您的入住体验，帮助其他用户更好地了解这个房源..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <!-- 图片上传 -->
        <el-form-item label="上传图片">
          <el-upload
            v-model:file-list="imageList"
            action="#"
            list-type="picture-card"
            :auto-upload="false"
            :limit="6"
            :on-preview="handlePreview"
            :on-remove="handleRemove"
            :before-upload="beforeUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-hint">最多上传6张图片，每张不超过5MB</div>
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            @click="handleSubmit"
            style="width: 200px"
          >
            {{ submitting ? '提交中...' : '提交评论' }}
          </el-button>
          <el-button size="large" @click="goBack" style="margin-left: 20px">
            取消
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-empty v-else description="订单不存在或无法评论" />
  </div>

  <!-- 图片预览对话框 -->
  <el-dialog v-model="previewVisible" title="图片预览" width="800px">
    <el-image :src="previewImageUrl" fit="contain" style="width: 100%" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture, Plus } from '@element-plus/icons-vue'
import { getOrderDetail } from '@/api/order'
import { createReview, checkReviewEligibility } from '@/api/review'
import { uploadImage } from '@/api/upload'

const route = useRoute()
const router = useRouter()

const order = ref(null)
const reviewFormRef = ref(null)
const submitting = ref(false)
const imageList = ref([])
const previewVisible = ref(false)
const previewImageUrl = ref('')

// 评论表单数据
const reviewForm = reactive({
  orderId: null,
  propertyId: null,
  overallRating: 0,
  serviceRating: 0,
  cleanlinessRating: 0,
  facilitiesRating: 0,
  locationRating: 0,
  comment: ''
})

// 表单验证规则
const reviewRules = {
  overallRating: [
    { required: true, message: '请选择综合评分', trigger: 'change' },
    { type: 'number', min: 1, max: 10, message: '评分必须在1-10分之间', trigger: 'change' }
  ],
  comment: [
    { required: true, message: '请输入评论内容', trigger: 'blur' },
    { min: 10, message: '评论内容至少10个字符', trigger: 'blur' }
  ]
}

// 获取订单详情
const fetchOrderDetail = async () => {
  try {
    const orderId = route.params.id || route.query.orderId
    if (!orderId) {
      ElMessage.error('订单ID不存在')
      router.back()
      return
    }

    const res = await getOrderDetail(orderId)
    if (res.code === 200) {
      order.value = res.data
      reviewForm.orderId = order.value.id
      reviewForm.propertyId = order.value.propertyId || order.value.propertyId

      // 检查是否可以评论
      await checkCanReview()
    } else {
      ElMessage.error(res.message || '获取订单详情失败')
      router.back()
    }
  } catch (error) {
    ElMessage.error('获取订单详情失败')
    router.back()
  }
}

// 检查是否可以评论
const checkCanReview = async () => {
  try {
    const res = await checkReviewEligibility(reviewForm.orderId)
    if (res.code === 200 && res.data) {
      if (!res.data.canReview) {
        ElMessage.warning(res.data.message || '该订单无法评论')
        router.back()
      }
    }
  } catch (error) {
    console.error('检查评论资格失败:', error)
  }
}

// 获取评分颜色
const getScoreColor = (score) => {
  if (score >= 8) return '#67c23a'
  if (score >= 6) return '#e6a23c'
  return '#f56c6c'
}

// 图片预览
const handlePreview = (file) => {
  previewImageUrl.value = file.url || URL.createObjectURL(file.raw)
  previewVisible.value = true
}

// 移除图片
const handleRemove = (file) => {
  const index = imageList.value.findIndex(item => item.uid === file.uid)
  if (index > -1) {
    imageList.value.splice(index, 1)
  }
}

// 上传前验证
const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB!')
    return false
  }
  return false // 阻止自动上传
}

// 提交评论
const handleSubmit = async () => {
  if (!reviewFormRef.value) return

  await reviewFormRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      try {
        // 上传图片到服务器
        const images = []
        for (const item of imageList.value) {
          if (item.url && !item.url.startsWith('blob:')) {
            // 已上传的图片，直接使用URL
            images.push(item.url)
          } else if (item.raw) {
            // 新上传的图片，上传到服务器
            try {
              const uploadRes = await uploadImage(item.raw)
              if (uploadRes.code === 200 && uploadRes.data && uploadRes.data.url) {
                images.push(uploadRes.data.url)
              }
            } catch (err) {
              console.error('图片上传失败:', err)
            }
          }
        }

        const reviewData = {
          orderId: reviewForm.orderId,
          propertyId: reviewForm.propertyId,
          overallRating: reviewForm.overallRating,
          serviceRating: reviewForm.serviceRating || reviewForm.overallRating,
          cleanlinessRating: reviewForm.cleanlinessRating || reviewForm.overallRating,
          facilitiesRating: reviewForm.facilitiesRating || reviewForm.overallRating,
          locationRating: reviewForm.locationRating || reviewForm.overallRating,
          comment: reviewForm.comment,
          images: images.length > 0 ? JSON.stringify(images) : null
        }

        const res = await createReview(reviewData)
        if (res.code === 200) {
          ElMessage.success('评论提交成功，感谢您的反馈！')
          // 跳转到用户首页
          router.push('/home')
        } else {
          ElMessage.error(res.message || '评论提交失败')
        }
      } catch (error) {
        console.error('提交评论失败:', error)
        ElMessage.error('评论提交失败，请稍后重试')
      } finally {
        submitting.value = false
      }
    } else {
      ElMessage.warning('请完善评论信息')
    }
  })
}

// 返回
const goBack = () => {
  router.back()
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  })
}

onMounted(() => {
  fetchOrderDetail()
})
</script>

<style scoped>
.create-review-container {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
}

.review-card {
  margin-top: 20px;
}

.order-info {
  display: flex;
  gap: 20px;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}

.property-image {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 120px;
  height: 120px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.property-details {
  flex: 1;
}

.property-details h3 {
  margin: 0 0 10px 0;
  font-size: 18px;
  color: #303133;
}

.property-address {
  margin: 0 0 10px 0;
  color: #909399;
  font-size: 14px;
}

.order-info-text {
  margin: 10px 0 0 0;
  color: #606266;
  font-size: 14px;
}

.rating-item {
  display: flex;
  align-items: center;
  gap: 15px;
}

.rating-hint {
  color: #909399;
  font-size: 12px;
}

.upload-hint {
  margin-top: 10px;
  color: #909399;
  font-size: 12px;
}

:deep(.el-upload--picture-card) {
  width: 100px;
  height: 100px;
}

:deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 100px;
  height: 100px;
}
</style>

