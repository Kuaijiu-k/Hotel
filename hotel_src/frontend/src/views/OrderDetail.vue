<template>
  <div class="order-detail morandi-theme">
    <div class="page-container">
      <!-- 顶部导航 -->
      <div class="back-bar">
        <el-button @click="goBack" :icon="ArrowLeft" text class="m-back-btn">返回</el-button>
        <h2 class="page-main-title">订单详情</h2>
      </div>

      <div v-if="order" class="detail-content">
        <!-- 订单状态卡片 -->
        <div class="status-card glass-card">
          <div class="status-header">
            <span class="status-tag" :class="getStatusClass(order.status)">
              {{ getStatusText(order.status) }}
            </span>
            <span class="order-no">订单号：{{ order.orderNo }}</span>
          </div>
          
          <el-steps :active="getStepActive(order.status)" align-center class="morandi-steps">
            <el-step title="待支付">
              <template #icon>
                <el-icon :size="22">
                  <Timer v-if="order.status === 0" />
                  <Check v-else-if="order.status > 0" />
                  <Close v-else />
                </el-icon>
              </template>
            </el-step>
            <el-step title="已支付">
              <template #icon>
                <el-icon :size="22">
                  <Wallet v-if="order.status === 1" />
                  <Check v-else-if="order.status > 1" />
                  <Timer v-else />
                </el-icon>
              </template>
            </el-step>
            <el-step title="已确认">
              <template #icon>
                <el-icon :size="22">
                  <DocumentChecked v-if="order.status === 2" />
                  <Check v-else-if="order.status > 2" />
                  <Timer v-else />
                </el-icon>
              </template>
            </el-step>
            <el-step title="已完成">
              <template #icon>
                <el-icon :size="22">
                  <CircleCheck v-if="order.status === 4" />
                  <Timer v-else />
                </el-icon>
              </template>
            </el-step>
          </el-steps>
        </div>

        <el-row :gutter="30" class="info-row">
          <!-- 左侧信息 -->
          <el-col :span="15">
            <!-- 订单信息 -->
            <div class="info-card glass-card">
              <h3 class="card-title"><el-icon><Document /></el-icon> 订单信息</h3>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">订单编号</span>
                  <span class="value">{{ order.orderNo }}</span>
                </div>
                <div class="info-item">
                  <span class="label">创建时间</span>
                  <span class="value">{{ formatDateTime(order.createdAt) }}</span>
                </div>
                <div class="info-item">
                  <span class="label">入住日期</span>
                  <span class="value">{{ order.checkInDate }}</span>
                </div>
                <div class="info-item">
                  <span class="label">退房日期</span>
                  <span class="value">{{ order.checkOutDate }}</span>
                </div>
                <div class="info-item">
                  <span class="label">入住晚数</span>
                  <span class="value">{{ order.totalNights }}晚</span>
                </div>
                <div class="info-item">
                  <span class="label">入住人数</span>
                  <span class="value">{{ order.guestCount }}人</span>
                </div>
              </div>
            </div>

            <!-- 创建订单人信息 -->
            <div class="info-card glass-card">
              <h3 class="card-title"><el-icon><User /></el-icon> 创建订单人信息</h3>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">姓名</span>
                  <span class="value">{{ order.createUserName || order.guestName || '-' }}</span>
                </div>
                <div class="info-item">
                  <span class="label">联系方式</span>
                  <span class="value">{{ order.createUserPhone || order.guestPhone || '-' }}</span>
                </div>
              </div>
            </div>

            <!-- 支付信息 -->
            <div class="info-card glass-card">
              <h3 class="card-title"><el-icon><CreditCard /></el-icon> 支付信息</h3>
              <div v-if="payment" class="info-grid">
                <div class="info-item">
                  <span class="label">支付单号</span>
                  <span class="value">{{ payment.paymentNo }}</span>
                </div>
                <div class="info-item">
                  <span class="label">支付状态</span>
                  <span class="value">
                    <span class="pay-status" :class="payment.paymentStatus === 1 ? 'paid' : 'pending'">
                      {{ payment.paymentStatus === 1 ? '已支付' : '待支付' }}
                    </span>
                  </span>
                </div>
                <div class="info-item">
                  <span class="label">支付方式</span>
                  <span class="value">{{ getPaymentMethod(payment.paymentMethod) }}</span>
                </div>
                <div class="info-item">
                  <span class="label">支付时间</span>
                  <span class="value">{{ formatDateTime(payment.paymentTime) }}</span>
                </div>
              </div>
              <p v-else class="no-data">暂无支付信息</p>
            </div>

            <!-- 备注信息 -->
            <div class="info-card glass-card">
              <h3 class="card-title"><el-icon><ChatDotRound /></el-icon> 备注信息</h3>
              <div class="remark-content">{{ order.remark || '无' }}</div>
            </div>
          </el-col>

          <!-- 右侧费用信息 -->
          <el-col :span="9">
            <div class="price-card glass-sticky-card">
              <h3 class="card-title"><el-icon><Money /></el-icon> 费用明细</h3>
              
              <div class="price-detail">
                <div class="price-row">
                  <span>房费</span>
                  <span>￥{{ order.baseAmount }}</span>
                </div>
                <div class="price-row">
                  <span>清洁费</span>
                  <span>￥{{ order.cleaningFee }}</span>
                </div>
                <div class="price-row">
                  <span>服务费</span>
                  <span>￥{{ order.serviceFee }}</span>
                </div>
                <el-divider />
                <div class="total-row">
                  <span class="total-label">订单总额</span>
                  <span class="total-amount">￥{{ order.totalAmount }}</span>
                </div>
              </div>

              <!-- 操作按钮 -->
              <div class="action-buttons">
                <el-button 
                  v-if="isNormalUser && order.status === 0" 
                  class="action-btn primary-btn" 
                  @click="handlePay"
                >
                  <el-icon><Wallet /></el-icon>
                  去支付
                </el-button>
                <el-button 
                  v-if="order.status === 0 || order.status === 1" 
                  class="action-btn danger-btn" 
                  @click="handleCancel"
                >
                  取消订单
                </el-button>
                <el-button 
                  v-if="isNormalUser && order.status === 1" 
                  class="action-btn warning-btn" 
                  @click="handleRefund"
                >
                  申请退款
                </el-button>
                <el-button
                  v-if="isNormalUser && order.status === 4 && canReview"
                  class="action-btn success-btn"
                  @click="handleReview"
                >
                  <el-icon><Edit /></el-icon>
                  写评论
                </el-button>
              </div>
            </div>
          </el-col>
        </el-row>
      </div>

      <el-empty v-else description="订单不存在" />
    </div>

    <!-- 退款申请对话框 -->
    <el-dialog v-model="refundDialogVisible" title="申请退款" width="480px" class="morandi-dialog">
      <el-form :model="refundForm" :rules="refundRules" ref="refundFormRef" label-width="100px">
        <el-form-item label="订单编号">
          <el-input :value="order?.orderNo" disabled />
        </el-form-item>
        <el-form-item label="订单金额">
          <el-input :value="'￥' + order?.totalAmount" disabled />
        </el-form-item>
        <el-form-item label="退款金额" prop="refundAmount">
          <el-input-number
            v-model="refundForm.refundAmount"
            :min="0.01"
            :max="order?.totalAmount || 0"
            :precision="2"
            :step="10"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="退款原因" prop="reason">
          <el-input
            v-model="refundForm.reason"
            type="textarea"
            :rows="4"
            placeholder="请输入退款原因"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRefund" :loading="refundLoading" class="dialog-confirm-btn">确认申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  Timer, 
  Wallet, 
  DocumentChecked, 
  CircleCheck, 
  Check, 
  Close,
  ArrowLeft,
  Document,
  User,
  CreditCard,
  ChatDotRound,
  Money,
  Edit
} from '@element-plus/icons-vue'
import { getOrderDetail, cancelOrder } from '@/api/order'
import { getPaymentStatus } from '@/api/order'
import { checkReviewEligibility } from '@/api/review'
import { applyRefund } from '@/api/refund'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const order = ref(null)
const payment = ref(null)
const canReview = ref(false)

// 退款相关
const refundDialogVisible = ref(false)
const refundLoading = ref(false)
const refundFormRef = ref(null)
const refundForm = reactive({
  refundAmount: 0,
  reason: ''
})
const refundRules = {
  refundAmount: [
    { required: true, message: '请输入退款金额', trigger: 'blur' }
  ],
  reason: [
    { required: true, message: '请输入退款原因', trigger: 'blur' },
    { min: 5, message: '退款原因至少5个字符', trigger: 'blur' }
  ]
}

// 判断是否为普通用户
const isNormalUser = computed(() => {
  return userStore.userInfo.role === 2
})

// 获取订单详情
const fetchOrderDetail = async () => {
  try {
    const res = await getOrderDetail(route.params.id)
    if (res.code === 200) {
      order.value = res.data
      // 获取支付信息
      fetchPaymentInfo()
      // 如果订单已完成，检查是否可以评论
      if (order.value.status === 4 && isNormalUser.value) {
        checkCanReview()
      }
    } else {
      ElMessage.error(res.message || '获取订单详情失败')
    }
  } catch (error) {
    ElMessage.error('获取订单详情失败')
  }
}

// 检查是否可以评论
const checkCanReview = async () => {
  try {
    const res = await checkReviewEligibility(order.value.id)
    if (res.code === 200 && res.data) {
      canReview.value = res.data.canReview || false
    }
  } catch (error) {
    console.error('检查评论资格失败:', error)
  }
}

// 获取支付信息
const fetchPaymentInfo = async () => {
  try {
    const res = await getPaymentStatus(order.value.id)
    if (res.code === 200 && res.data) {
      payment.value = res.data
    }
  } catch (error) {
    // 支付信息可选
  }
}

// 返回
const goBack = () => {
  router.back()
}

// 去支付
const handlePay = () => {
  // 判断当前路由，如果是用户前台页面，跳转到用户前台支付页面
  if (route.path.startsWith('/my-orders')) {
    router.push(`/my-orders/${order.value.id}/payment`)
  } else {
    router.push(`/orders/${order.value.id}/payment`)
  }
}

// 取消订单
const handleCancel = async () => {
  try {
    await ElMessageBox.prompt('请输入取消原因', '取消订单', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPattern: /.+/,
      inputErrorMessage: '请输入取消原因'
    }).then(async ({ value }) => {
      const res = await cancelOrder(order.value.id, { reason: value })
      if (res.code === 200) {
        ElMessage.success('订单取消成功')
        fetchOrderDetail()
      } else {
        ElMessage.error(res.message || '订单取消失败')
      }
    })
  } catch (error) {
    // 用户取消操作
  }
}

// 申请退款
const handleRefund = () => {
  // 初始化退款表单
  refundForm.refundAmount = order.value?.totalAmount || 0
  refundForm.reason = ''
  refundDialogVisible.value = true
}

// 提交退款申请
const submitRefund = async () => {
  if (!refundFormRef.value) return
  
  await refundFormRef.value.validate(async (valid) => {
    if (valid) {
      refundLoading.value = true
      try {
        const res = await applyRefund({
          orderId: order.value.id,
          refundAmount: refundForm.refundAmount,
          reason: refundForm.reason
        })
        
        if (res.code === 200) {
          ElMessage.success('退款申请提交成功')
          refundDialogVisible.value = false
          // 刷新订单详情
          fetchOrderDetail()
        } else {
          ElMessage.error(res.message || '退款申请失败')
        }
      } catch (error) {
        console.error('退款申请失败:', error)
        ElMessage.error(error.message || '退款申请失败')
      } finally {
        refundLoading.value = false
      }
    }
  })
}

// 写评论
const handleReview = () => {
  // 判断当前路由，如果是用户前台页面，跳转到用户前台评论页面
  if (route.path.startsWith('/my-orders')) {
    router.push(`/my-orders/${order.value.id}/review`)
  } else {
    router.push(`/orders/${order.value.id}/review`)
  }
}

// 获取步骤激活状态
const getStepActive = (status) => {
  if (status === 3 || status === 5) return 0 // 已取消或已退款
  if (status === 0) return 0
  if (status === 1) return 1
  if (status === 2) return 2
  if (status === 4) return 4
  return 0
}

// 获取状态样式class
const getStatusClass = (status) => {
  const classes = {
    0: 'status-pending',
    1: 'status-paid',
    2: 'status-confirmed',
    3: 'status-cancelled',
    4: 'status-completed',
    5: 'status-refunded'
  }
  return classes[status] || ''
}

// 获取状态类型
const getStatusType = (status) => {
  const types = { 0: 'warning', 1: 'success', 2: 'success', 3: 'info', 4: 'success', 5: 'danger' }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = { 0: '待支付', 1: '已支付', 2: '已确认', 3: '已取消', 4: '已完成', 5: '已退款' }
  return texts[status] || '未知'
}

// 获取支付方式
const getPaymentMethod = (method) => {
  const methods = { 1: '支付宝', 2: '微信支付', 3: '银行卡' }
  return methods[method] || '未知'
}

// 格式化日期时间
const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  fetchOrderDetail()
})
</script>

<style scoped>
/* 莫兰迪紫色主题 */
.morandi-theme {
  --m-purple-dark: #6D6A85;
  --m-purple-mid: #928DAB;
  --m-purple-light: #B8A9C9;
  --m-bg: #F4F3F7;
  --m-text: #4A4458;
  --m-text-light: #7A7589;
}

.order-detail {
  background-color: var(--m-bg);
  min-height: 100vh;
}

.page-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 40px 60px;
}

/* 顶部导航 */
.back-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 30px;
}

.m-back-btn {
  color: var(--m-purple-dark) !important;
  font-size: 15px;
  font-weight: 500;
}

.page-main-title {
  font-size: 26px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin: 0;
}

/* 玻璃态卡片 */
.glass-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-radius: 20px;
  padding: 28px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 10px 30px rgba(109, 106, 133, 0.06);
  margin-bottom: 24px;
}

/* 状态卡片 */
.status-card {
  padding: 32px 40px;
}

.status-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
}

.status-tag {
  padding: 8px 20px;
  border-radius: 25px;
  font-size: 15px;
  font-weight: 600;
}

.status-pending {
  background: rgba(230, 162, 60, 0.12);
  color: #d99429;
}

.status-paid {
  background: rgba(103, 194, 58, 0.12);
  color: #5daf34;
}

.status-confirmed {
  background: rgba(146, 141, 171, 0.15);
  color: var(--m-purple-dark);
}

.status-cancelled {
  background: rgba(245, 108, 108, 0.12);
  color: #e45656;
}

.status-completed {
  background: rgba(103, 194, 58, 0.12);
  color: #5daf34;
}

.status-refunded {
  background: rgba(144, 147, 153, 0.12);
  color: #7a7d82;
}

.order-no {
  font-size: 14px;
  color: var(--m-text-light);
}

/* 步骤条 */
.morandi-steps :deep(.el-step__title) {
  font-size: 13px;
  color: var(--m-text-light);
}

.morandi-steps :deep(.el-step__title.is-finish),
.morandi-steps :deep(.el-step__title.is-process) {
  color: var(--m-purple-dark);
  font-weight: 500;
}

.morandi-steps :deep(.el-step__icon) {
  color: var(--m-purple-mid);
}

.morandi-steps :deep(.el-step__line) {
  background-color: rgba(146, 141, 171, 0.2);
}

/* 信息卡片 */
.info-card {
  margin-bottom: 20px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin: 0 0 20px 0;
}

.card-title .el-icon {
  font-size: 18px;
  color: var(--m-purple-mid);
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-item .label {
  font-size: 13px;
  color: var(--m-text-light);
}

.info-item .value {
  font-size: 15px;
  color: var(--m-text);
  font-weight: 500;
}

.pay-status {
  padding: 4px 12px;
  border-radius: 15px;
  font-size: 12px;
  font-weight: 500;
}

.pay-status.paid {
  background: rgba(103, 194, 58, 0.12);
  color: #5daf34;
}

.pay-status.pending {
  background: rgba(230, 162, 60, 0.12);
  color: #d99429;
}

.no-data {
  color: var(--m-text-light);
  font-size: 14px;
  margin: 0;
}

.remark-content {
  padding: 16px;
  background: var(--m-bg);
  border-radius: 12px;
  color: var(--m-text);
  font-size: 14px;
  line-height: 1.6;
  min-height: 60px;
}

/* 右侧价格卡片 */
.glass-sticky-card {
  position: sticky;
  top: 40px;
  background: #fff;
  border-radius: 24px;
  padding: 32px;
  box-shadow: 0 30px 60px rgba(109, 106, 133, 0.1);
}

.price-detail {
  margin: 20px 0;
}

.price-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 14px;
  font-size: 15px;
  color: var(--m-text);
}

.total-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.total-label {
  font-size: 16px;
  font-weight: 600;
  color: var(--m-purple-dark);
}

.total-amount {
  font-size: 30px;
  font-weight: 700;
  color: var(--m-purple-dark);
  font-family: 'Georgia', serif;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 25px;
}

.action-btn {
  width: 100%;
  height: 48px;
  border-radius: 14px !important;
  font-size: 15px !important;
  font-weight: 500 !important;
  border: none !important;
  transition: all 0.3s ease;
}

.action-btn.primary-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  color: #fff !important;
}

.action-btn.primary-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(109, 106, 133, 0.3);
}

.action-btn.danger-btn {
  background: rgba(245, 108, 108, 0.1) !important;
  color: #e45656 !important;
}

.action-btn.danger-btn:hover {
  background: rgba(245, 108, 108, 0.2) !important;
}

.action-btn.warning-btn {
  background: rgba(230, 162, 60, 0.1) !important;
  color: #d99429 !important;
}

.action-btn.warning-btn:hover {
  background: rgba(230, 162, 60, 0.2) !important;
}

.action-btn.success-btn {
  background: rgba(103, 194, 58, 0.1) !important;
  color: #5daf34 !important;
}

.action-btn.success-btn:hover {
  background: rgba(103, 194, 58, 0.2) !important;
}

/* 对话框 */
.morandi-dialog :deep(.el-dialog) {
  border-radius: 20px;
}

.dialog-confirm-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
}

/* Element Plus 覆盖 */
:deep(.el-divider) {
  margin: 24px 0;
  border-color: rgba(146, 141, 171, 0.12);
}

/* 响应式 */
@media (max-width: 992px) {
  .page-container {
    padding: 20px;
  }
  
  .info-row .el-col {
    width: 100%;
    max-width: 100%;
    flex: 0 0 100%;
  }
  
  .glass-sticky-card {
    position: relative;
    top: 0;
    margin-top: 20px;
  }
  
  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
