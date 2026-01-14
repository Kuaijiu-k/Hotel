<template>
  <div class="payment-page morandi-theme">
    <div class="payment-container">
      <!-- 待支付头部 -->
      <div class="payment-header">
        <div class="status-icon-wrap">
          <el-icon class="loading-icon"><Wallet /></el-icon>
        </div>
        <h1>待支付金额</h1>
        <div class="big-price">￥{{ order?.totalAmount }}</div>
        <p class="order-id">订单号：{{ order?.orderNo }}</p>
      </div>

      <!-- 支付方式选择 -->
      <div class="payment-methods-grid" v-if="order">
        <h3 class="select-title">选择支付方式</h3>
        
        <div 
          v-for="method in paymentMethods" 
          :key="method.id"
          class="pay-option-card"
          :class="{ active: paymentMethod === method.id }"
          @click="paymentMethod = method.id"
        >
          <img v-if="method.icon" :src="method.icon" class="method-icon" />
          <el-icon v-else :size="28" class="method-icon-el"><component :is="method.iconComponent" /></el-icon>
          <div class="method-info">
            <span class="method-name">{{ method.name }}</span>
            <span class="method-desc">{{ method.desc }}</span>
          </div>
          <el-icon v-if="paymentMethod === method.id" class="check-icon"><CircleCheckFilled /></el-icon>
        </div>

        <!-- 支付按钮 -->
        <el-button 
          type="primary" 
          class="pay-now-btn" 
          @click="handlePay"
          :loading="paying"
          :disabled="order.status !== 0"
        >
          <el-icon v-if="!paying"><Lock /></el-icon>
          {{ paying ? '支付中...' : `确认支付 ￥${order?.totalAmount}` }}
        </el-button>

        <!-- 订单状态提示 -->
        <el-alert
          v-if="order.status !== 0"
          title="该订单已支付或已取消"
          type="warning"
          :closable="false"
          class="status-alert"
        />

        <p class="safe-hint">
          <el-icon><Lock /></el-icon> 安全支付环境保障
        </p>
      </div>

      <!-- 加载状态 -->
      <div v-else class="loading-state">
        <el-icon class="is-loading" :size="40"><Loading /></el-icon>
        <p>加载订单信息中...</p>
      </div>
    </div>

    <!-- 支付二维码对话框 -->
    <el-dialog v-model="qrcodeVisible" title="扫码支付" width="420px" :close-on-click-modal="false" class="qrcode-dialog">
      <div class="qrcode-container">
        <div class="qrcode-placeholder">
          <el-icon :size="100" class="qr-icon"><Grid /></el-icon>
          <p>请使用{{ getPaymentMethodName(paymentMethod) }}扫码支付</p>
          <div class="amount">￥{{ order?.totalAmount }}</div>
        </div>
        
        <el-divider />
        
        <div class="payment-tips">
          <p>提示：这是模拟支付，点击下方按钮完成支付</p>
          <el-button type="success" @click="simulatePaymentSuccess" class="simulate-btn">
            <el-icon><CircleCheckFilled /></el-icon>
            模拟支付成功
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, markRaw } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CreditCard, Grid, Wallet, Lock, CircleCheckFilled, Loading } from '@element-plus/icons-vue'
import { getOrderDetail } from '@/api/order'
import { createPayment, paymentNotify } from '@/api/order'

const route = useRoute()
const router = useRouter()

const order = ref(null)
const paymentMethod = ref(1)
const paying = ref(false)
const qrcodeVisible = ref(false)
const paymentRecord = ref(null)

// 支付方式配置
const paymentMethods = [
  {
    id: 1,
    name: '支付宝支付',
    desc: '推荐使用，安全快捷',
    icon: 'https://gw.alipayobjects.com/mdn/rms_f8c6a0/afts/img/A*9nEjQ5WVn5cAAAAAAAAAAAAAARQnAQ'
  },
  {
    id: 2,
    name: '微信支付',
    desc: '微信扫码支付',
    icon: 'https://res.wx.qq.com/a/wx_fed/assets/res/NTI4MWU5.ico'
  },
  {
    id: 3,
    name: '银行卡支付',
    desc: '支持多种银行卡',
    iconComponent: markRaw(CreditCard)
  }
]

// 获取订单详情
const fetchOrderDetail = async () => {
  try {
    const res = await getOrderDetail(route.params.id)
    if (res.code === 200) {
      order.value = res.data
      if (order.value.status !== 0) {
        ElMessage.warning('该订单不是待支付状态')
      }
    } else {
      ElMessage.error(res.message || '获取订单详情失败')
      router.back()
    }
  } catch (error) {
    ElMessage.error('获取订单详情失败')
    router.back()
  }
}

// 发起支付
const handlePay = async () => {
  if (order.value.status !== 0) {
    ElMessage.warning('订单状态不正确，无法支付')
    return
  }

  paying.value = true
  try {
    // 创建支付记录
    const res = await createPayment({
      orderId: order.value.id,
      paymentMethod: paymentMethod.value
    })
    
    if (res.code === 200) {
      paymentRecord.value = res.data
      // 显示支付二维码
      qrcodeVisible.value = true
    } else {
      ElMessage.error(res.message || '创建支付失败')
    }
  } catch (error) {
    ElMessage.error('创建支付失败')
  } finally {
    paying.value = false
  }
}

// 模拟支付成功
const simulatePaymentSuccess = async () => {
  try {
    // 调用支付回调接口
    const res = await paymentNotify(paymentRecord.value.id, {
      status: 'success'
    })
    
    if (res.code === 200) {
      ElMessage.success('支付成功！')
      qrcodeVisible.value = false
      
      // 延迟跳转到订单详情
      setTimeout(() => {
        // 判断当前路由，如果是用户前台页面，跳转到用户前台订单详情
        if (route.path.startsWith('/my-orders')) {
          router.push(`/my-orders/${order.value.id}`)
        } else {
          router.push(`/orders/${order.value.id}`)
        }
      }, 1000)
    } else {
      ElMessage.error(res.message || '支付失败')
    }
  } catch (error) {
    ElMessage.error('支付失败')
  }
}

// 返回
const goBack = () => {
  router.back()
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

// 获取支付方式名称
const getPaymentMethodName = (method) => {
  const names = { 1: '支付宝', 2: '微信支付', 3: '银行卡' }
  return names[method] || '未知'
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

.payment-page {
  background-color: var(--m-bg);
  min-height: 100vh;
}

.payment-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 60px 20px 80px;
}

/* 头部样式 */
.payment-header {
  text-align: center;
  margin-bottom: 50px;
}

.status-icon-wrap {
  width: 80px;
  height: 80px;
  margin: 0 auto 20px;
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.loading-icon {
  font-size: 40px;
  color: #fff;
}

.payment-header h1 {
  font-size: 18px;
  color: var(--m-text-light);
  font-weight: 500;
  margin: 0 0 10px 0;
}

.big-price {
  font-size: 48px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin: 15px 0;
  font-family: 'Georgia', serif;
}

.order-id {
  font-size: 14px;
  color: var(--m-text-light);
  margin: 0;
}

/* 支付方式选择 */
.payment-methods-grid {
  background: white;
  border-radius: 24px;
  padding: 30px;
  box-shadow: 0 20px 50px rgba(109, 106, 133, 0.1);
}

.select-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin: 0 0 20px 0;
}

.pay-option-card {
  background: var(--m-bg);
  border: 2px solid transparent;
  border-radius: 16px;
  padding: 18px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  margin-bottom: 14px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.pay-option-card:hover {
  background: #f0eff5;
}

.pay-option-card.active {
  border-color: var(--m-purple-mid);
  background: #f9f8fb;
  transform: scale(1.02);
  box-shadow: 0 8px 20px rgba(146, 141, 171, 0.15);
}

.method-icon {
  width: 32px;
  height: 32px;
  object-fit: contain;
}

.method-icon-el {
  color: var(--m-purple-dark);
}

.method-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.method-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--m-text);
}

.method-desc {
  font-size: 12px;
  color: var(--m-text-light);
}

.check-icon {
  font-size: 24px;
  color: var(--m-purple-mid);
}

/* 支付按钮 */
.pay-now-btn {
  width: 100%;
  height: 56px;
  margin-top: 25px;
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
  border-radius: 16px !important;
  font-size: 17px !important;
  font-weight: 600 !important;
  letter-spacing: 1px;
  transition: all 0.3s ease;
}

.pay-now-btn:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 12px 25px rgba(109, 106, 133, 0.35);
}

.pay-now-btn:disabled {
  background: linear-gradient(135deg, #c4c1d0 0%, #a8a5b5 100%) !important;
}

.status-alert {
  margin-top: 20px;
  border-radius: 12px;
}

.safe-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 20px;
  font-size: 13px;
  color: var(--m-text-light);
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 60px 0;
  color: var(--m-purple-mid);
}

.loading-state p {
  margin-top: 15px;
  color: var(--m-text-light);
}

/* 二维码对话框 */
.qrcode-dialog :deep(.el-dialog) {
  border-radius: 24px;
}

.qrcode-container {
  text-align: center;
}

.qrcode-placeholder {
  padding: 30px;
  background: var(--m-bg);
  border-radius: 16px;
}

.qr-icon {
  color: var(--m-purple-mid);
}

.qrcode-placeholder p {
  margin: 15px 0;
  color: var(--m-text-light);
}

.qrcode-placeholder .amount {
  font-size: 36px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin-top: 20px;
  font-family: 'Georgia', serif;
}

.payment-tips {
  padding: 20px;
}

.payment-tips p {
  margin-bottom: 15px;
  color: var(--m-text-light);
}

.simulate-btn {
  background: linear-gradient(135deg, #67c23a 0%, #5daf34 100%) !important;
  border: none !important;
  border-radius: 12px !important;
  height: 44px;
  font-size: 15px;
}

.simulate-btn:hover {
  transform: translateY(-2px);
}
</style>
