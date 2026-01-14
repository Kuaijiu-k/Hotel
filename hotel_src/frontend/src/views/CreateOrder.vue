<template>
  <div class="booking-page morandi-theme">
    <div class="page-container">
      <!-- 顶部导航 -->
      <div class="back-bar">
        <el-button @click="goBack" :icon="ArrowLeft" text class="m-back-btn">返回房源</el-button>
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
                :src="property?.images?.[0] || '/placeholder.jpg'" 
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
                <span class="p-type">{{ property?.propertyType || '精品民宿' }}</span>
                <h4>{{ property?.name }}</h4>
                <p class="p-loc"><el-icon><Location /></el-icon> {{ property?.city }} · {{ property?.address }}</p>
                <p class="p-capacity"><el-icon><User /></el-icon> 最多容纳 {{ property?.capacity }} 人</p>
              </div>
            </div>

            <el-divider />

            <!-- 预订信息表单 -->
            <div class="form-block">
              <h3 class="section-title">入住信息</h3>
              <el-form ref="formRef" :model="formData" :rules="rules" label-position="top">
                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="入住日期" prop="checkInDate">
                      <el-date-picker
                        v-model="formData.checkInDate"
                        type="date"
                        placeholder="选择入住日期"
                        :disabled-date="disabledCheckInDate"
                        value-format="YYYY-MM-DD"
                        @change="handleDateChange"
                        class="m-date-picker"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="退房日期" prop="checkOutDate">
                      <el-date-picker
                        v-model="formData.checkOutDate"
                        type="date"
                        placeholder="选择退房日期"
                        :disabled-date="disabledCheckOutDate"
                        value-format="YYYY-MM-DD"
                        @change="handleDateChange"
                        class="m-date-picker"
                      />
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-row :gutter="20">
                  <el-col :span="12">
                    <el-form-item label="入住人数" prop="guestCount">
                      <el-input-number
                        v-model="formData.guestCount"
                        :min="1"
                        :max="property?.capacity || 10"
                        controls-position="right"
                        class="m-input-number"
                      />
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-form-item label="备注信息">
                  <el-input
                    v-model="formData.remark"
                    type="textarea"
                    :rows="3"
                    placeholder="请输入备注信息（选填）"
                    maxlength="200"
                    show-word-limit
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
            
            <div v-if="priceInfo" class="price-detail">
              <div class="price-row">
                <span>￥{{ property?.basePrice }} × {{ priceInfo.nights }}晚</span>
                <span>￥{{ priceInfo.baseAmount }}</span>
              </div>
              <div class="price-row">
                <span>清洁费</span>
                <span>￥{{ priceInfo.cleaningFee }}</span>
              </div>
              <div class="price-row">
                <span>服务费</span>
                <span>￥{{ priceInfo.serviceFee }}</span>
              </div>
              <el-divider />
              <div class="total-row">
                <span class="total-label">总计 (CNY)</span>
                <span class="total-amount">￥{{ priceInfo.totalAmount }}</span>
              </div>
            </div>

            <div v-else class="price-placeholder">
              <el-empty description="请选择入住和退房日期" :image-size="80" />
            </div>

            <!-- 房态检查提示 -->
            <el-alert
              v-if="availabilityChecked && !isAvailable"
              title="所选日期房源不可用"
              type="error"
              :closable="false"
              class="availability-alert"
            />

            <el-alert
              v-if="availabilityChecked && isAvailable"
              title="所选日期房源可预订"
              type="success"
              :closable="false"
              class="availability-alert"
            />

            <!-- 提交按钮 -->
            <el-button
              type="primary"
              class="purple-submit-btn"
              :disabled="!canSubmit"
              :loading="submitting"
              @click="handleSubmit"
            >
              <el-icon v-if="!submitting"><Check /></el-icon>
              {{ submitting ? '提交中...' : '确认并提交订单' }}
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Location, User, ArrowLeft, Picture, Check, Lock } from '@element-plus/icons-vue'
import { getPropertyDetail } from '@/api/property'
import { calculatePrice, checkAvailability, createOrder } from '@/api/order'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const property = ref(null)
const priceInfo = ref(null)
const availabilityChecked = ref(false)
const isAvailable = ref(false)
const submitting = ref(false)

const formData = reactive({
  propertyId: route.query.propertyId,
  checkInDate: '',
  checkOutDate: '',
  guestCount: 1,
  remark: ''
})

const rules = {
  checkInDate: [{ required: true, message: '请选择入住日期', trigger: 'change' }],
  checkOutDate: [{ required: true, message: '请选择退房日期', trigger: 'change' }],
  guestCount: [{ required: true, message: '请输入入住人数', trigger: 'blur' }]
}

// 是否可以提交
const canSubmit = computed(() => {
  const result = formData.checkInDate && 
         formData.checkOutDate && 
         formData.guestCount && 
         availabilityChecked.value && 
         isAvailable.value &&
         !submitting.value
  
  return result
})

// 禁用入住日期
const disabledCheckInDate = (date) => {
  return date < new Date(new Date().setHours(0, 0, 0, 0))
}

// 禁用退房日期
const disabledCheckOutDate = (date) => {
  if (!formData.checkInDate) return true
  const checkIn = new Date(formData.checkInDate)
  return date <= checkIn
}

// 日期变化
const handleDateChange = async () => {
  if (formData.checkInDate && formData.checkOutDate) {
    try {
      await Promise.all([
        fetchPriceInfo(),
        checkPropertyAvailability()
      ])
    } catch (error) {
      console.error('价格或房态检查失败:', error)
    }
  } else {
    priceInfo.value = null
    availabilityChecked.value = false
    isAvailable.value = false
  }
}

// 获取房源详情
const fetchPropertyDetail = async () => {
  try {
    const res = await getPropertyDetail(formData.propertyId)
    if (res.code === 200) {
      property.value = res.data
    } else {
      ElMessage.error('获取房源信息失败')
      router.back()
    }
  } catch (error) {
    ElMessage.error('获取房源信息失败')
    router.back()
  }
}

// 获取价格信息
const fetchPriceInfo = async () => {
  try {
    const res = await calculatePrice({
      propertyId: formData.propertyId,
      checkInDate: formData.checkInDate,
      checkOutDate: formData.checkOutDate
    })
    if (res.code === 200) {
      priceInfo.value = res.data
    }
  } catch (error) {
    ElMessage.error('计算价格失败')
  }
}

// 检查房态
const checkPropertyAvailability = async () => {
  try {
    const res = await checkAvailability({
      propertyId: formData.propertyId,
      checkInDate: formData.checkInDate,
      checkOutDate: formData.checkOutDate
    })
    if (res.code === 200) {
      availabilityChecked.value = true
      isAvailable.value = res.data
    }
  } catch (error) {
    ElMessage.error('检查房态失败')
  }
}

// 提交订单
const handleSubmit = async () => {
  console.log('=== handleSubmit 被调用 ===')
  
  // 验证表单
  try {
    await formRef.value.validate()
    console.log('表单验证通过')
  } catch (error) {
    console.error('表单验证失败:', error)
    ElMessage.error('请填写完整的订单信息')
    return
  }

  // 检查房源是否可用
  if (!isAvailable.value) {
    ElMessage.error('所选日期房源不可用')
    return
  }

  submitting.value = true
  try {
    console.log('创建订单，提交数据:', formData)
    const res = await createOrder(formData)
    console.log('创建订单响应:', res)
    
    if (res.code === 200) {
      ElMessage.success('订单创建成功')
      router.push(`/orders/${res.data.id}`)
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

// 强制提交（测试用）
const forceSubmit = async () => {
  console.log('=== forceSubmit 强制提交被调用 ===')
  ElMessage.info('强制提交功能被触发')
  
  if (!formData.propertyId) {
    ElMessage.error('缺少房源ID')
    return
  }
  
  if (!formData.checkInDate || !formData.checkOutDate) {
    ElMessage.error('请选择入住和退房日期')
    return
  }
  
  submitting.value = true
  try {
    console.log('强制创建订单，提交数据:', JSON.stringify(formData, null, 2))
    const res = await createOrder(formData)
    console.log('创建订单响应:', JSON.stringify(res, null, 2))
    
    if (res && res.code === 200) {
      ElMessage.success('订单创建成功！')
      setTimeout(() => {
        router.push(`/orders/${res.data.id}`)
      }, 1000)
    } else {
      ElMessage.error(res?.message || '订单创建失败')
    }
  } catch (error) {
    console.error('创建订单异常:', error)
    ElMessage.error('网络错误：' + (error.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

// 返回
const goBack = () => {
  router.back()
}

onMounted(() => {
  if (!formData.propertyId) {
    ElMessage.error('缺少房源信息')
    router.back()
    return
  }
  fetchPropertyDetail()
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
}

.m-date-picker {
  width: 100%;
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

.price-placeholder {
  padding: 30px 0;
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
