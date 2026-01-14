<template>
  <div class="property-calendar">
    <el-card shadow="never">
      <template #header>
        <div class="calendar-header">
          <h3 v-if="canEdit">房态日历管理</h3>
          <h3 v-else>房态日历</h3>
          <div class="month-selector">
            <el-button @click="previousMonth" :icon="ArrowLeft" circle />
            <span class="current-month">{{ currentMonth }}</span>
            <el-button @click="nextMonth" :icon="ArrowRight" circle />
          </div>
        </div>
      </template>

      <!-- 日历网格 -->
      <div v-loading="loading" class="calendar-grid">
        <!-- 星期标题 -->
        <div class="calendar-weekdays">
          <div v-for="day in weekdays" :key="day" class="weekday">{{ day }}</div>
        </div>

        <!-- 日期网格 -->
        <div class="calendar-days">
          <div
            v-for="(day, index) in calendarDays"
            :key="index"
            :class="getDayClass(day, canEdit)"
            @click="handleDayClick(day)"
          >
            <div v-if="day.date" class="day-content">
              <div class="day-number">{{ day.day }}</div>
              <div class="day-price" :class="{ 'custom-price': day.isCustomPrice }">
                ¥{{ day.price }}
              </div>
              <div class="day-status" :class="getStatusClass(day.status)">
                {{ getStatusText(day.status) }}
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 图例说明 -->
      <div class="calendar-legend">
        <div class="legend-item">
          <span class="legend-color available"></span>
          <span>可预订</span>
        </div>
        <div class="legend-item">
          <span class="legend-color unavailable"></span>
          <span>不可预订</span>
        </div>
        <div class="legend-item">
          <span class="legend-color custom-price-indicator"></span>
          <span>自定义价格</span>
        </div>
      </div>
    </el-card>

    <!-- 查看/编辑日期对话框 -->
    <el-dialog
      v-model="editDialogVisible"
      :title="canEdit ? '编辑日期' : '查看日期信息'"
      width="400px"
    >
      <el-form v-if="selectedDay" :model="editForm" label-width="80px">
        <el-form-item label="日期">
          <el-input :value="selectedDay.date" disabled />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number
            v-if="canEdit"
            v-model="editForm.price"
            :min="0"
            :precision="2"
            style="width: 100%"
          />
          <el-input
            v-else
            :value="'\u00a5' + selectedDay.price"
            disabled
          />
          <el-button
            v-if="canEdit && selectedDay.isCustomPrice"
            type="text"
            size="small"
            @click="resetToBasePrice"
          >
            恢复基础价格 (¥{{ basePrice }})
          </el-button>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-if="canEdit" v-model="editForm.status">
            <el-radio :value="1">可预订</el-radio>
            <el-radio :value="0">不可预订</el-radio>
          </el-radio-group>
          <el-input
            v-else
            :value="getStatusText(editForm.status)"
            disabled
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">关闭</el-button>
        <el-button v-if="canEdit" type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import {
  getPropertyCalendar,
  updateCalendarPrices,
  updateCalendarAvailability
} from '@/api/calendar'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  propertyId: {
    type: Number,
    required: true
  }
})

const loading = ref(false)
const saving = ref(false)
const editDialogVisible = ref(false)
const currentDate = ref(new Date())
const calendarData = ref(null)
const selectedDay = ref(null)
const basePrice = ref(0)

const userStore = useUserStore()
const router = useRouter()

const editForm = ref({
  price: 0,
  status: 1
})

const weekdays = ['日', '一', '二', '三', '四', '五', '六']

// 检查用户是否有编辑权限
const canEdit = computed(() => {
  const userInfo = userStore.userInfo
  // 只有房东（role: 3）可以编辑，管理员（role: 1）不能编辑
  // 如果用户信息未加载完成，暂时不允许编辑
  return userInfo && userInfo.id && userInfo.role === 3
})

// 当前月份字符串
const currentMonth = computed(() => {
  const year = currentDate.value.getFullYear()
  const month = String(currentDate.value.getMonth() + 1).padStart(2, '0')
  return `${year}-${month}`
})

// 日历天数数据
const calendarDays = computed(() => {
  if (!calendarData.value) return []

  const year = currentDate.value.getFullYear()
  const month = currentDate.value.getMonth()
  
  // 本月第一天
  const firstDay = new Date(year, month, 1)
  const firstDayOfWeek = firstDay.getDay()
  
  // 本月天数
  const daysInMonth = new Date(year, month + 1, 0).getDate()
  
  // 构建日历数组
  const days = []
  
  // 填充前面的空白
  for (let i = 0; i < firstDayOfWeek; i++) {
    days.push({ date: null })
  }
  
  // 填充本月日期
  for (let day = 1; day <= daysInMonth; day++) {
    const dateStr = `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`
    const dayData = calendarData.value.days?.find(d => d.date === dateStr) || {}
    
    days.push({
      date: dateStr,
      day: day,
      price: dayData.price || basePrice.value,
      status: dayData.status !== undefined ? dayData.status : 1,
      isCustomPrice: dayData.isCustomPrice || false
    })
  }
  
  return days
})

// 获取日期样式类
const getDayClass = (day, canEdit = true) => {
  if (!day.date) return 'calendar-day empty'
  
  const classes = ['calendar-day']
  if (day.status === 0) {
    classes.push('unavailable')
  } else {
    classes.push('available')
  }
  
  // 今天
  const today = new Date().toISOString().split('T')[0]
  if (day.date === today) {
    classes.push('today')
  }
  
  // 如果不能编辑，移除cursor-pointer样式
  if (!canEdit) {
    classes.push('no-edit')
  }
  
  return classes.join(' ')
}

// 获取状态类
const getStatusClass = (status) => {
  return status === 1 ? 'status-available' : 'status-unavailable'
}

// 获取状态文本
const getStatusText = (status) => {
  return status === 1 ? '可订' : '不可订'
}

// 上一月
const previousMonth = () => {
  const newDate = new Date(currentDate.value)
  newDate.setMonth(newDate.getMonth() - 1)
  currentDate.value = newDate
}

// 下一月
const nextMonth = () => {
  const newDate = new Date(currentDate.value)
  newDate.setMonth(newDate.getMonth() + 1)
  currentDate.value = newDate
}

// 点击日期
const handleDayClick = (day) => {
  if (!day.date) return
  
  selectedDay.value = day
  editForm.value = {
    price: day.price,
    status: day.status
  }
  
  // 如果用户不能编辑，显示提示
  if (!canEdit.value) {
    ElMessage.info('您只能查看日历信息，无法编辑')
  }
  
  editDialogVisible.value = true
}

// 恢复基础价格
const resetToBasePrice = () => {
  // 检查权限
  if (!canEdit.value) {
    ElMessage.warning('您没有权限修改房态日历')
    return
  }
  editForm.value.price = basePrice.value
}

// 保存修改
const handleSave = async () => {
  if (!selectedDay.value) return
  
  // 检查权限
  if (!canEdit.value) {
    ElMessage.error('您没有权限修改房态日历')
    editDialogVisible.value = false
    return
  }
  
  saving.value = true
  try {
    // 更新价格
    const priceChanged = editForm.value.price !== selectedDay.value.price
    if (priceChanged) {
      await updateCalendarPrices(props.propertyId, [{
        date: selectedDay.value.date,
        price: editForm.value.price
      }])
    }
    
    // 更新状态
    const statusChanged = editForm.value.status !== selectedDay.value.status
    if (statusChanged) {
      await updateCalendarAvailability(props.propertyId, [{
        date: selectedDay.value.date,
        status: editForm.value.status
      }])
    }
    
    if (priceChanged || statusChanged) {
      ElMessage.success('保存成功')
      editDialogVisible.value = false
      // 刷新数据
      await loadCalendarData()
    } else {
      ElMessage.info('没有修改')
      editDialogVisible.value = false
    }
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

// 加载日历数据
const loadCalendarData = async () => {
  loading.value = true
  try {
    const res = await getPropertyCalendar(props.propertyId, currentMonth.value)
    if (res.code === 200) {
      calendarData.value = res.data
      basePrice.value = res.data.basePrice
    } else {
      ElMessage.error(res.message || '加载日历数据失败')
    }
  } catch (error) {
    console.error('加载日历数据失败:', error)
    ElMessage.error('加载日历数据失败')
  } finally {
    loading.value = false
  }
}

// 监听月份变化
watch(currentMonth, () => {
  loadCalendarData()
})

onMounted(() => {
  loadCalendarData()
})
</script>

<style scoped>
.property-calendar {
  width: 100%;
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.calendar-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.month-selector {
  display: flex;
  align-items: center;
  gap: 15px;
}

.current-month {
  font-size: 16px;
  font-weight: 500;
  min-width: 100px;
  text-align: center;
}

.calendar-grid {
  margin-top: 20px;
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 1px;
  background-color: #f0f0f0;
  margin-bottom: 1px;
}

.weekday {
  background-color: #fafafa;
  padding: 12px;
  text-align: center;
  font-weight: 600;
  color: #666;
}

.calendar-days {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 1px;
  background-color: #f0f0f0;
}

.calendar-day {
  background-color: white;
  min-height: 90px;
  padding: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.calendar-day.empty {
  background-color: #fafafa;
  cursor: default;
}

.calendar-day:not(.empty):hover {
  background-color: #f5f7fa;
  transform: scale(1.02);
}

.calendar-day.no-edit {
  cursor: default;
}

.calendar-day.no-edit:hover {
  transform: none;
}

.calendar-day.today {
  border: 2px solid #409eff;
}

.calendar-day.available {
  border-left: 3px solid #67c23a;
}

.calendar-day.unavailable {
  border-left: 3px solid #f56c6c;
  background-color: #fef0f0;
}

.day-content {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.day-number {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.day-price {
  font-size: 14px;
  color: #409eff;
  font-weight: 500;
}

.day-price.custom-price {
  color: #e6a23c;
}

.day-status {
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 3px;
  text-align: center;
}

.status-available {
  background-color: #f0f9ff;
  color: #67c23a;
}

.status-unavailable {
  background-color: #fef0f0;
  color: #f56c6c;
}

.calendar-legend {
  display: flex;
  gap: 20px;
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px solid #ebeef5;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #606266;
}

.legend-color {
  width: 20px;
  height: 20px;
  border-radius: 3px;
}

.legend-color.available {
  background-color: #67c23a;
}

.legend-color.unavailable {
  background-color: #f56c6c;
}

.legend-color.custom-price-indicator {
  background-color: #e6a23c;
}
</style>
