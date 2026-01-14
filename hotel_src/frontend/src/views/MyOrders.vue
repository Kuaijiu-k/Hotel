<template>
  <div class="my-orders morandi-theme">
    <div class="page-container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h2 class="page-title">我的订单</h2>
        <p class="page-subtitle">查看和管理您的所有预订</p>
      </div>
      
      <!-- 状态筛选Tab -->
      <div class="tabs-wrapper">
        <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="morandi-tabs">
          <el-tab-pane label="全部订单" name="all"></el-tab-pane>
          <el-tab-pane label="待支付" name="pending"></el-tab-pane>
          <el-tab-pane label="已支付" name="paid"></el-tab-pane>
          <el-tab-pane label="已完成" name="completed"></el-tab-pane>
          <el-tab-pane label="已取消" name="cancelled"></el-tab-pane>
        </el-tabs>
      </div>

      <!-- 订单列表 -->
      <div class="order-list" v-loading="loading">
        <el-empty v-if="!loading && orderList.length === 0" description="暂无订单" />
        
        <div
          v-for="order in orderList"
          :key="order.id"
          class="order-card glass-card"
        >
          <!-- 订单头部 -->
          <div class="order-header">
            <div class="order-info">
              <span class="order-number">订单号：{{ order.id }}</span>
              <span class="order-date">{{ formatDate(order.createdAt) }}</span>
            </div>
            <span class="status-tag" :class="getStatusClass(order.status)">
              {{ getStatusText(order.status) }}
            </span>
          </div>

          <!-- 订单内容 -->
          <div class="order-content">
            <div class="property-info">
              <el-image
                :src="getImageUrl(order)"
                fit="cover"
                class="property-image"
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon :size="28"><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <div class="property-details">
                <h4>{{ order.propertyName }}</h4>
                <p class="loc"><el-icon><Location /></el-icon> {{ order.propertyCity }} · {{ order.propertyAddress }}</p>
                <p class="dates"><el-icon><Calendar /></el-icon> {{ order.checkInDate }} 至 {{ order.checkOutDate }}</p>
                <p class="guests"><el-icon><User /></el-icon> 入住 {{ order.guestCount }} 人</p>
              </div>
            </div>

            <div class="order-price">
              <p class="price-label">订单金额</p>
              <p class="price-value">￥{{ order.totalPrice || order.totalAmount || 0 }}</p>
            </div>

            <div class="order-actions">
              <el-button
                v-if="order.status === 0"
                type="primary"
                class="action-btn primary-btn"
                @click="handlePayment(order.id)"
              >
                <el-icon><Wallet /></el-icon>
                去支付
              </el-button>
              <el-button
                v-if="order.status === 1 || order.status === 2"
                class="action-btn warning-btn"
                @click="handleRefund(order.id)"
              >
                申请退款
              </el-button>
              <el-button
                class="action-btn"
                @click="viewOrderDetail(order.id)"
              >
                查看详情
              </el-button>
              <el-button
                v-if="order.status === 0"
                class="action-btn danger-btn"
                @click="handleCancel(order.id)"
              >
                取消订单
              </el-button>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination" v-if="total > 0">
          <el-pagination
            :current-page="currentPage"
            :page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
            @current-change="handlePageChange"
            background
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture, Location, Calendar, User, Wallet } from '@element-plus/icons-vue'
import { getOrderList, cancelOrder, refundOrder } from '@/api/order'

const router = useRouter()

const loading = ref(false)
const activeTab = ref('all')
const orderList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 状态映射
const statusMap = {
  0: { text: '待支付', type: 'warning' },
  1: { text: '已支付', type: 'success' },
  2: { text: '已确认', type: 'primary' },
  3: { text: '已取消', type: 'danger' },
  4: { text: '已完成', type: 'info' },
  5: { text: '已退款', type: 'info' }
}

const getStatusText = (status) => {
  return statusMap[status]?.text || '未知'
}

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

// 获取图片URL（后端已返回完整OSS URL）
const getImageUrl = (order) => {
  if (order.propertyImages && order.propertyImages.length > 0) {
    return order.propertyImages[0]
  }
  return ''
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 加载订单列表
const loadOrderList = async () => {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value
    }

    // 根据tab过滤状态
    if (activeTab.value !== 'all') {
      const statusFilter = {
        'pending': 0,
        'paid': 1,
        'completed': 2,
        'cancelled': 3
      }
      params.status = statusFilter[activeTab.value]
    }

    const res = await getOrderList(params)
    
    if (res.code === 200) {
      orderList.value = res.data.records || []
      // 打印调试信息，查看图片数据
      console.log('Order list:', orderList.value)
      if (orderList.value.length > 0) {
        console.log('First order images:', orderList.value[0].propertyImages)
      }
      total.value = res.data.total || 0
    } else {
      ElMessage.error(res.message || '加载订单列表失败')
    }
  } catch (error) {
    console.error('加载订单列表失败:', error)
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

// Tab切换
const handleTabChange = () => {
  currentPage.value = 1
  loadOrderList()
}

// 分页变化
const handlePageChange = (page) => {
  currentPage.value = page
  loadOrderList()
}

// 查看订单详情
const viewOrderDetail = (orderId) => {
  router.push(`/my-orders/${orderId}`)
}

// 去支付
const handlePayment = (orderId) => {
  router.push(`/my-orders/${orderId}/payment`)
}

// 取消订单
const handleCancel = async (orderId) => {
  try {
    await ElMessageBox.confirm('确定要取消该订单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await cancelOrder(orderId, { reason: '用户主动取消' })
    
    if (res.code === 200) {
      ElMessage.success('订单已取消')
      loadOrderList()
    } else {
      ElMessage.error(res.message || '取消订单失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消订单失败:', error)
      ElMessage.error('取消订单失败')
    }
  }
}

// 申请退款
const handleRefund = async (orderId) => {
  try {
    const { value: reason } = await ElMessageBox.prompt('请输入退款原因', '申请退款', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '请说明退款原因',
      inputValidator: (value) => {
        if (!value || value.trim() === '') {
          return '请输入退款原因'
        }
        return true
      }
    })

    const res = await refundOrder(orderId, { reason })
    
    if (res.code === 200) {
      ElMessage.success('退款申请已提交')
      loadOrderList()
    } else {
      ElMessage.error(res.message || '退款申请失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('退款申请失败:', error)
      ElMessage.error('退款申请失败')
    }
  }
}

onMounted(() => {
  loadOrderList()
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

.my-orders {
  background-color: var(--m-bg);
  min-height: 100vh;
}

.page-container {
  max-width: 1100px;
  margin: 0 auto;
  padding: 40px 30px 60px;
}

/* 页面标题 */
.page-header {
  margin-bottom: 30px;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin: 0 0 8px 0;
}

.page-subtitle {
  font-size: 15px;
  color: var(--m-text-light);
  margin: 0;
}

/* Tab样式 */
.tabs-wrapper {
  margin-bottom: 25px;
}

.morandi-tabs :deep(.el-tabs__item) {
  color: var(--m-text-light);
  font-size: 15px;
  font-weight: 500;
}

.morandi-tabs :deep(.el-tabs__item.is-active) {
  color: var(--m-purple-dark);
}

.morandi-tabs :deep(.el-tabs__active-bar) {
  background-color: var(--m-purple-mid);
}

/* 订单卡片 */
.glass-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-radius: 20px;
  padding: 24px 28px;
  margin-bottom: 20px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 10px 30px rgba(109, 106, 133, 0.08);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.glass-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 40px rgba(109, 106, 133, 0.12);
}

/* 订单头部 */
.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 18px;
  border-bottom: 1px solid rgba(146, 141, 171, 0.12);
  margin-bottom: 18px;
}

.order-info {
  display: flex;
  gap: 18px;
  align-items: center;
}

.order-number {
  font-weight: 600;
  color: var(--m-purple-dark);
  font-size: 15px;
}

.order-date {
  font-size: 13px;
  color: var(--m-text-light);
}

/* 状态标签 */
.status-tag {
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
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

/* 订单内容 */
.order-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 25px;
}

.property-info {
  display: flex;
  gap: 18px;
  flex: 1;
}

.property-image {
  width: 140px;
  height: 100px;
  border-radius: 14px;
  flex-shrink: 0;
  background-color: var(--m-bg);
  overflow: hidden;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background-color: var(--m-bg);
  color: var(--m-purple-mid);
}

.property-details {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.property-details h4 {
  margin: 0 0 10px 0;
  font-size: 17px;
  font-weight: 600;
  color: var(--m-purple-dark);
}

.property-details p {
  margin: 4px 0;
  font-size: 13px;
  color: var(--m-text-light);
  display: flex;
  align-items: center;
  gap: 6px;
}

.property-details p .el-icon {
  font-size: 14px;
  color: var(--m-purple-mid);
}

/* 价格 */
.order-price {
  text-align: center;
  padding: 0 25px;
  border-left: 1px solid rgba(146, 141, 171, 0.12);
}

.price-label {
  font-size: 13px;
  color: var(--m-text-light);
  margin: 0 0 6px 0;
}

.price-value {
  font-size: 26px;
  color: var(--m-purple-dark);
  font-weight: 700;
  margin: 0;
  font-family: 'Georgia', serif;
}

/* 操作按钮 */
.order-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 110px;
}

.action-btn {
  border-radius: 10px !important;
  font-size: 13px !important;
  padding: 8px 16px !important;
  border: none !important;
  background: var(--m-bg) !important;
  color: var(--m-text) !important;
  transition: all 0.25s ease;
}

.action-btn:hover {
  background: rgba(146, 141, 171, 0.15) !important;
  color: var(--m-purple-dark) !important;
}

.action-btn.primary-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  color: #fff !important;
}

.action-btn.primary-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 15px rgba(109, 106, 133, 0.3);
}

.action-btn.warning-btn {
  background: rgba(230, 162, 60, 0.1) !important;
  color: #d99429 !important;
}

.action-btn.warning-btn:hover {
  background: rgba(230, 162, 60, 0.2) !important;
}

.action-btn.danger-btn {
  background: rgba(245, 108, 108, 0.1) !important;
  color: #e45656 !important;
}

.action-btn.danger-btn:hover {
  background: rgba(245, 108, 108, 0.2) !important;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 40px;
}

.pagination :deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: var(--m-purple-mid);
}

/* 响应式 */
@media (max-width: 900px) {
  .order-content {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .order-price {
    border-left: none;
    border-top: 1px solid rgba(146, 141, 171, 0.12);
    padding: 15px 0 0;
    width: 100%;
    text-align: left;
  }
  
  .order-actions {
    flex-direction: row;
    width: 100%;
    margin-top: 15px;
  }
}

@media (max-width: 600px) {
  .property-info {
    flex-direction: column;
  }
  
  .property-image {
    width: 100%;
    height: 160px;
  }
}
</style>
