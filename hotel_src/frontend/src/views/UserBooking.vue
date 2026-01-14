<template>
  <div class="booking-page morandi-theme">
    <div class="page-container">
      <!-- 顶部导航 -->
      <div class="back-bar">
        <el-button @click="handleBack" :icon="ArrowLeft" text class="m-back-btn">返回房源</el-button>
        <h2 class="page-main-title">确认您的旅程</h2>
      </div>

      <el-row :gutter="40" v-loading="loading" class="main-content">
        <!-- 左侧：房源信息和表单 -->
        <el-col :span="15">
          <div class="glass-section-card">
            <h3 class="section-title">您的行程</h3>
            
            <!-- 房源摘要 -->
            <div v-if="property" class="property-summary-box">
              <el-image
                :src="property.images?.[0] || '/placeholder.jpg'"
                fit="cover"
                class="p-img"
              >
                <template #error>
                  <div class="image-placeholder">
                    <el-icon :size="40"><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <div class="p-info">
                <span class="p-type">{{ property.propertyType || '精品民宿' }}</span>
                <h4>{{ property.name }}</h4>
                <p class="p-loc"><el-icon><Location /></el-icon> {{ property.city }} · {{ property.address }}</p>
                <p class="p-capacity"><el-icon><User /></el-icon> 最多容纳 {{ property.capacity || property.maxGuests }} 人</p>
              </div>
            </div>

            <el-divider />

            <!-- 预订信息表单 -->
            <div class="form-block">
              <h3 class="section-title">入住信息</h3>
              <el-form :model="bookingForm" :rules="rules" ref="formRef" label-position="top">
                <el-form-item label="入住 / 退房日期" prop="checkInDate">
                  <BookingDatePicker
                    v-model="dateRange"
                    :property-id="bookingForm.propertyId"
                    :base-price="property?.basePrice || property?.price"
                    @change="onDateChange"
                  />
                </el-form-item>

                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="入住人数" prop="guestCount">
                      <el-input-number
                        v-model="bookingForm.guestCount"
                        :min="1"
                        :max="property?.capacity || property?.maxGuests || 10"
                        class="m-input-number"
                      />
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-form-item label="备注信息">
                  <el-input
                    v-model="bookingForm.remark"
                    type="textarea"
                    :rows="3"
                    placeholder="请输入特殊需求（选填）"
                    class="m-textarea"
                  />
                </el-form-item>
              </el-form>
            </div>
          </div>
        </el-col>

        <!-- 右侧：价格明细 -->
        <el-col :span="9">
          <div class="glass-sticky-card">
            <h3 class="section-title">价格详情</h3>
            
            <div class="price-detail" v-loading="priceLoading">
              <div class="price-row">
                <span>房费 ({{ nights }}晚)</span>
                <span>￥{{ priceInfo.baseAmount || roomPrice }}</span>
              </div>
              <div v-if="priceInfo.cleaningFee > 0" class="price-row">
                <span>清洁费</span>
                <span>￥{{ priceInfo.cleaningFee }}</span>
              </div>
              <div v-if="priceInfo.serviceFee > 0" class="price-row">
                <span>服务费</span>
                <span>￥{{ priceInfo.serviceFee }}</span>
              </div>
              <el-divider />
              <div class="total-row">
                <span class="total-label">总计 (CNY)</span>
                <span class="total-amount">￥{{ priceInfo.totalAmount || totalPrice }}</span>
              </div>
            </div>
            
            <!-- 房态不可用提示 -->
            <el-alert
              v-if="!isAvailable && nights > 0"
              title="所选日期房源不可用"
              type="warning"
              :closable="false"
              class="availability-alert"
            />

            <el-button
              type="primary"
              class="purple-submit-btn"
              @click="submitOrder"
              :loading="submitting"
              :disabled="!canSubmit || !isAvailable"
            >
              <el-icon v-if="!submitting"><Check /></el-icon>
              {{ submitting ? '提交中...' : (!isAvailable && nights > 0 ? '日期不可用' : '确认并提交订单') }}
            </el-button>

            <p class="safe-hint">
              <el-icon><Lock /></el-icon> 您的支付信息将被安全加密保护
            </p>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Picture, Location, User, Check, Lock } from '@element-plus/icons-vue'
import { getPropertyDetail } from '@/api/property'
import { createOrder, calculatePrice, checkAvailability } from '@/api/order'
import BookingDatePicker from '@/components/BookingDatePicker.vue'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const submitting = ref(false)
const property = ref(null)
const formRef = ref(null)

// 预订表单
const bookingForm = reactive({
  propertyId: route.query.propertyId,
  checkInDate: route.query.checkInDate || '',
  checkOutDate: route.query.checkOutDate || '',
  guestCount: parseInt(route.query.guestCount) || 2,
  remark: ''
})

// 日期范围（用于日期选择器组件）
const dateRange = computed({
  get: () => ({
    checkInDate: bookingForm.checkInDate,
    checkOutDate: bookingForm.checkOutDate
  }),
  set: (val) => {
    bookingForm.checkInDate = val.checkInDate
    bookingForm.checkOutDate = val.checkOutDate
  }
})

// 日期变更回调
const onDateChange = (dates) => {
  bookingForm.checkInDate = dates.checkInDate
  bookingForm.checkOutDate = dates.checkOutDate
}

// 表单验证规则
const rules = {
  checkInDate: [
    { required: true, message: '请选择入住日期', trigger: 'change' }
  ],
  checkOutDate: [
    { required: true, message: '请选择退房日期', trigger: 'change' }
  ],
  guestCount: [
    { required: true, message: '请输入入住人数', trigger: 'blur' }
  ]
}

// 价格信息
const priceInfo = reactive({
  nights: 0,
  baseAmount: 0,
  cleaningFee: 0,
  serviceFee: 0,
  totalAmount: 0
})
const priceLoading = ref(false)
const isAvailable = ref(true)

// 计算入住天数
const nights = computed(() => {
  if (!bookingForm.checkInDate || !bookingForm.checkOutDate) return 0
  const start = new Date(bookingForm.checkInDate)
  const end = new Date(bookingForm.checkOutDate)
  return Math.ceil((end - start) / (1000 * 60 * 60 * 24))
})

// 计算房费
const roomPrice = computed(() => {
  if (!property.value || nights.value <= 0) return 0
  const price = property.value.basePrice || property.value.price || 0
  return nights.value * price
})

// 计算总价
const totalPrice = computed(() => {
  return roomPrice.value
})

// 是否可以提交
const canSubmit = computed(() => {
  return bookingForm.propertyId &&
    bookingForm.checkInDate &&
    bookingForm.checkOutDate &&
    bookingForm.guestCount > 0 &&
    nights.value > 0
})

// 返回上一页
const handleBack = () => {
  router.back()
}

// 日期限制
const disabledStartDate = (time) => {
  return time.getTime() < Date.now() - 8.64e7
}

const disabledEndDate = (time) => {
  if (!bookingForm.checkInDate) return time.getTime() < Date.now() - 8.64e7
  return time.getTime() <= new Date(bookingForm.checkInDate).getTime()
}

// 加载房源详情
const loadPropertyDetail = async () => {
  if (!bookingForm.propertyId) {
    ElMessage.error('缺少房源信息')
    router.back()
    return
  }

  loading.value = true
  try {
    const res = await getPropertyDetail(bookingForm.propertyId)
    
    if (res.code === 200) {
      property.value = res.data
      
      // 解析图片JSON字符串
      if (property.value.images && typeof property.value.images === 'string') {
        try {
          property.value.images = JSON.parse(property.value.images)
        } catch (e) {
          property.value.images = []
        }
      }
      
      // 加载完成后获取价格和房态
      if (bookingForm.checkInDate && bookingForm.checkOutDate) {
        await Promise.all([fetchPriceInfo(), checkPropertyAvailability()])
      }
    } else {
      ElMessage.error(res.message || '加载房源详情失败')
    }
  } catch (error) {
    console.error('加载房源详情失败:', error)
    ElMessage.error('加载房源详情失败')
  } finally {
    loading.value = false
  }
}

// 获取订单价格（使用日历价格）
const fetchPriceInfo = async () => {
  if (!bookingForm.propertyId || !bookingForm.checkInDate || !bookingForm.checkOutDate) {
    return
  }
  
  priceLoading.value = true
  try {
    const res = await calculatePrice({
      propertyId: bookingForm.propertyId,
      checkInDate: bookingForm.checkInDate,
      checkOutDate: bookingForm.checkOutDate
    })
    
    if (res.code === 200 && res.data) {
      priceInfo.nights = res.data.nights || 0
      priceInfo.baseAmount = res.data.baseAmount || 0
      priceInfo.cleaningFee = res.data.cleaningFee || 0
      priceInfo.serviceFee = res.data.serviceFee || 0
      priceInfo.totalAmount = res.data.totalAmount || 0
    }
  } catch (error) {
    console.error('计算价格失败:', error)
  } finally {
    priceLoading.value = false
  }
}

// 检查房态可用性
const checkPropertyAvailability = async () => {
  if (!bookingForm.propertyId || !bookingForm.checkInDate || !bookingForm.checkOutDate) {
    isAvailable.value = true
    return
  }
  
  try {
    const res = await checkAvailability({
      propertyId: bookingForm.propertyId,
      checkInDate: bookingForm.checkInDate,
      checkOutDate: bookingForm.checkOutDate
    })
    
    if (res.code === 200) {
      isAvailable.value = res.data === true
    }
  } catch (error) {
    console.error('检查房态失败:', error)
    isAvailable.value = true // 出错时默认可用
  }
}

// 监听日期变化，重新获取价格和房态
watch(
  () => [bookingForm.checkInDate, bookingForm.checkOutDate],
  async ([newCheckIn, newCheckOut]) => {
    if (newCheckIn && newCheckOut && bookingForm.propertyId) {
      await Promise.all([fetchPriceInfo(), checkPropertyAvailability()])
    }
  },
  { immediate: false }
)

// 提交订单
const submitOrder = async () => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
  } catch (error) {
    ElMessage.error('请填写完整的订单信息')
    return
  }

  submitting.value = true
  try {
    const res = await createOrder(bookingForm)
    
    if (res.code === 200) {
      ElMessage.success('订单创建成功')
      
      // 跳转到订单详情或订单列表
      if (res.data && res.data.id) {
        router.push(`/my-orders/${res.data.id}`)
      } else {
        router.push('/my-orders')
      }
    } else {
      ElMessage.error(res.message || '订单创建失败')
    }
  } catch (error) {
    console.error('创建订单失败:', error)
    ElMessage.error(error.message || '订单创建失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadPropertyDetail()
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

.booking-page {
  background-color: var(--m-bg);
  min-height: 100vh;
  padding-bottom: 60px;
}

.page-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 40px;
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
.glass-section-card {
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 24px;
  padding: 40px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 20px 40px rgba(109, 106, 133, 0.06);
  overflow: visible;
}

.section-title {
  color: var(--m-purple-dark);
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 25px 0;
}

/* 房源摘要 */
.property-summary-box {
  display: flex;
  gap: 24px;
  padding: 20px;
  background: rgba(146, 141, 171, 0.06);
  border-radius: 16px;
}

.p-img {
  width: 180px;
  height: 130px;
  border-radius: 12px;
  flex-shrink: 0;
  object-fit: cover;
}

.image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f0f0;
  color: var(--m-purple-mid);
}

.p-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.p-type {
  background: rgba(146, 141, 171, 0.15);
  color: var(--m-purple-dark);
  padding: 4px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  width: fit-content;
  margin-bottom: 8px;
}

.p-info h4 {
  font-size: 20px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin: 0 0 10px 0;
}

.p-loc, .p-capacity {
  font-size: 14px;
  color: var(--m-text-light);
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 4px 0;
}

/* 表单样式 */
.form-block {
  margin-top: 10px;
  overflow: visible;
}

.m-input-number {
  width: 100%;
}

.m-textarea {
  border-radius: 12px;
}

:deep(.el-form-item__label) {
  color: var(--m-purple-dark);
  font-weight: 500;
}

:deep(.el-input__wrapper),
:deep(.el-textarea__inner) {
  border-radius: 12px;
}

:deep(.el-input__wrapper:focus),
:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--m-purple-mid);
}

/* 确保表单项不会截断内容 */
:deep(.el-form-item) {
  overflow: visible;
}

:deep(.el-form-item__content) {
  overflow: visible;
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
  margin-top: 20px;
}

.price-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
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
  font-size: 28px;
  font-weight: 700;
  color: var(--m-purple-dark);
  font-family: 'Georgia', serif;
}

.availability-alert {
  margin-top: 20px;
  border-radius: 12px;
}

/* 紫色提交按钮 */
.purple-submit-btn {
  width: 100%;
  height: 55px;
  margin-top: 25px;
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
  border-radius: 16px !important;
  font-size: 17px !important;
  font-weight: 600 !important;
  letter-spacing: 1px;
  transition: all 0.3s ease;
}

.purple-submit-btn:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 12px 25px rgba(109, 106, 133, 0.35);
}

.purple-submit-btn:disabled {
  background: linear-gradient(135deg, #c4c1d0 0%, #a8a5b5 100%) !important;
}

.safe-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 16px;
  font-size: 13px;
  color: var(--m-text-light);
}

/* Element Plus 样式覆盖 */
:deep(.el-divider) {
  margin: 28px 0;
  border-color: rgba(146, 141, 171, 0.15);
}

/* 响应式 */
@media (max-width: 992px) {
  .page-container {
    padding: 20px;
  }
  
  .main-content .el-col {
    width: 100%;
    max-width: 100%;
    flex: 0 0 100%;
  }
  
  .glass-sticky-card {
    position: relative;
    top: 0;
    margin-top: 30px;
  }
}

@media (max-width: 768px) {
  .property-summary-box {
    flex-direction: column;
  }
  
  .p-img {
    width: 100%;
    height: 180px;
  }
}
</style>
