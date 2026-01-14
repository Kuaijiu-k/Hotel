<template>
  <div class="booking-date-picker">
    <!-- 日期选择头部 -->
    <div class="date-header" @click="toggleCalendar">
      <div class="date-item">
        <div class="date-label">入住</div>
        <div class="date-value" :class="{ placeholder: !checkInDate }">
          {{ checkInDate ? formatDisplayDate(checkInDate) : '选择日期' }}
        </div>
      </div>
      <div class="nights-info" v-if="nights > 0">
        <span class="nights-count">{{ nights }}晚</span>
      </div>
      <div class="date-item">
        <div class="date-label">退房</div>
        <div class="date-value" :class="{ placeholder: !checkOutDate }">
          {{ checkOutDate ? formatDisplayDate(checkOutDate) : '选择日期' }}
        </div>
      </div>
    </div>

    <!-- 日历面板 -->
    <div class="calendar-panel" v-show="showCalendar">
      <!-- 月份导航 -->
      <div class="calendar-nav">
        <el-button :icon="ArrowLeft" text @click="prevMonth" :disabled="!canGoPrev" />
        <div class="month-titles">
          <span class="month-title">{{ formatMonthTitle(currentMonth) }}</span>
          <span class="month-title">{{ formatMonthTitle(nextMonth) }}</span>
        </div>
        <el-button :icon="ArrowRight" text @click="nextMonthNav" />
      </div>

      <!-- 双月日历 -->
      <div class="calendars-container">
        <!-- 当前月 -->
        <div class="calendar-month">
          <div class="weekday-header">
            <span v-for="day in weekDays" :key="day" class="weekday">{{ day }}</span>
          </div>
          <div class="days-grid">
            <div 
              v-for="(day, index) in currentMonthDays" 
              :key="'current-' + index"
              class="day-cell"
              :class="getDayClass(day)"
              @click="selectDate(day)"
            >
              <template v-if="day.date">
                <span class="day-number">{{ day.day }}</span>
                <span class="day-price" v-if="day.price && day.isAvailable">{{ day.price }}</span>
                <span class="day-unavailable" v-if="!day.isAvailable">不可订</span>
              </template>
            </div>
          </div>
        </div>

        <!-- 下个月 -->
        <div class="calendar-month">
          <div class="weekday-header">
            <span v-for="day in weekDays" :key="day" class="weekday">{{ day }}</span>
          </div>
          <div class="days-grid">
            <div 
              v-for="(day, index) in nextMonthDays" 
              :key="'next-' + index"
              class="day-cell"
              :class="getDayClass(day)"
              @click="selectDate(day)"
            >
              <template v-if="day.date">
                <span class="day-number">{{ day.day }}</span>
                <span class="day-price" v-if="day.price && day.isAvailable">{{ day.price }}</span>
                <span class="day-unavailable" v-if="!day.isAvailable">不可订</span>
              </template>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部信息 -->
      <div class="calendar-footer">
        <div class="footer-tips">
          <span class="tip-item">* 将鼠标悬浮在日期上查看节假日信息</span>
        </div>
        <div class="footer-info" v-if="checkInDate && checkOutDate">
          <span class="selected-range">
            {{ formatDisplayDate(checkInDate) }} - {{ formatDisplayDate(checkOutDate) }} ({{ nights }}晚)
          </span>
        </div>
        <div class="footer-note">所有日期均为当地时间</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import { getPropertyCalendar } from '@/api/calendar'

const props = defineProps({
  propertyId: {
    type: [Number, String],
    required: true
  },
  modelValue: {
    type: Object,
    default: () => ({ checkInDate: '', checkOutDate: '' })
  },
  basePrice: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const showCalendar = ref(false)
const currentMonth = ref(new Date())
const calendarData = ref({})
const selectingCheckOut = ref(false)

const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

// 计算属性
const checkInDate = computed(() => props.modelValue.checkInDate)
const checkOutDate = computed(() => props.modelValue.checkOutDate)

const nights = computed(() => {
  if (!checkInDate.value || !checkOutDate.value) return 0
  const start = new Date(checkInDate.value)
  const end = new Date(checkOutDate.value)
  return Math.ceil((end - start) / (1000 * 60 * 60 * 24))
})

const nextMonth = computed(() => {
  const next = new Date(currentMonth.value)
  next.setMonth(next.getMonth() + 1)
  return next
})

const canGoPrev = computed(() => {
  const today = new Date()
  return currentMonth.value.getFullYear() > today.getFullYear() ||
    (currentMonth.value.getFullYear() === today.getFullYear() && 
     currentMonth.value.getMonth() >= today.getMonth())
})

// 生成月份日期数据
const generateMonthDays = (date) => {
  const year = date.getFullYear()
  const month = date.getMonth()
  const firstDay = new Date(year, month, 1)
  const lastDay = new Date(year, month + 1, 0)
  const daysInMonth = lastDay.getDate()
  const startWeekday = firstDay.getDay()
  
  const days = []
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  
  // 填充前面的空白
  for (let i = 0; i < startWeekday; i++) {
    days.push({ date: null, day: '', price: null, isAvailable: true })
  }
  
  // 填充日期
  const monthKey = `${year}-${String(month + 1).padStart(2, '0')}`
  const monthData = calendarData.value[monthKey] || {}
  
  for (let d = 1; d <= daysInMonth; d++) {
    const dateStr = `${year}-${String(month + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const dateObj = new Date(year, month, d)
    const isPast = dateObj < today
    
    const dayData = monthData[dateStr] || {}
    
    days.push({
      date: dateStr,
      day: d,
      price: dayData.price || props.basePrice,
      isAvailable: !isPast && (dayData.status !== 0) && (dayData.remainingRooms > 0),
      isPast,
      isToday: dateObj.getTime() === today.getTime(),
      isSelected: dateStr === checkInDate.value || dateStr === checkOutDate.value,
      isInRange: isDateInRange(dateStr),
      isCheckIn: dateStr === checkInDate.value,
      isCheckOut: dateStr === checkOutDate.value
    })
  }
  
  return days
}

const currentMonthDays = computed(() => generateMonthDays(currentMonth.value))
const nextMonthDays = computed(() => generateMonthDays(nextMonth.value))

// 判断日期是否在选择范围内
const isDateInRange = (dateStr) => {
  if (!checkInDate.value || !checkOutDate.value) return false
  return dateStr > checkInDate.value && dateStr < checkOutDate.value
}

// 获取日期单元格样式类
const getDayClass = (day) => {
  if (!day.date) return 'empty'
  
  const classes = []
  if (day.isPast) classes.push('disabled')
  if (!day.isAvailable) classes.push('unavailable')
  if (day.isToday) classes.push('today')
  if (day.isCheckIn) classes.push('check-in')
  if (day.isCheckOut) classes.push('check-out')
  if (day.isInRange) classes.push('in-range')
  if (day.isSelected) classes.push('selected')
  
  return classes.join(' ')
}

// 选择日期
const selectDate = (day) => {
  if (!day.date || day.isPast || !day.isAvailable) return
  
  if (!selectingCheckOut.value) {
    // 选择入住日期
    emit('update:modelValue', {
      checkInDate: day.date,
      checkOutDate: ''
    })
    selectingCheckOut.value = true
  } else {
    // 选择退房日期
    if (day.date <= checkInDate.value) {
      // 如果选择的日期早于入住日期，重新选择入住日期
      emit('update:modelValue', {
        checkInDate: day.date,
        checkOutDate: ''
      })
    } else {
      emit('update:modelValue', {
        checkInDate: checkInDate.value,
        checkOutDate: day.date
      })
      selectingCheckOut.value = false
      showCalendar.value = false
      emit('change', { checkInDate: checkInDate.value, checkOutDate: day.date })
    }
  }
}

// 切换日历显示
const toggleCalendar = () => {
  showCalendar.value = !showCalendar.value
}

// 月份导航
const prevMonth = () => {
  if (!canGoPrev.value) return
  const prev = new Date(currentMonth.value)
  prev.setMonth(prev.getMonth() - 1)
  currentMonth.value = prev
  loadCalendarData()
}

const nextMonthNav = () => {
  const next = new Date(currentMonth.value)
  next.setMonth(next.getMonth() + 1)
  currentMonth.value = next
  loadCalendarData()
}

// 格式化日期显示
const formatDisplayDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const month = date.getMonth() + 1
  const day = date.getDate()
  const weekday = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
  return `${month}月${day}日(${weekday})`
}

const formatMonthTitle = (date) => {
  return `${date.getFullYear()}年${date.getMonth() + 1}月`
}

// 加载日历数据
const loadCalendarData = async () => {
  if (!props.propertyId) return
  
  try {
    // 加载当前月和下个月的数据
    const currentMonthStr = `${currentMonth.value.getFullYear()}-${String(currentMonth.value.getMonth() + 1).padStart(2, '0')}`
    const nextMonthStr = `${nextMonth.value.getFullYear()}-${String(nextMonth.value.getMonth() + 1).padStart(2, '0')}`
    
    const [res1, res2] = await Promise.all([
      getPropertyCalendar(props.propertyId, currentMonthStr),
      getPropertyCalendar(props.propertyId, nextMonthStr)
    ])
    
    const processData = (res, monthKey) => {
      if (res.code === 200 && res.data?.days) {
        const monthData = {}
        res.data.days.forEach(day => {
          monthData[day.date] = {
            price: day.price,
            status: day.status,
            remainingRooms: day.remainingRooms
          }
        })
        calendarData.value[monthKey] = monthData
      }
    }
    
    processData(res1, currentMonthStr)
    processData(res2, nextMonthStr)
  } catch (error) {
    console.error('加载日历数据失败:', error)
  }
}

// 点击外部关闭日历
const handleClickOutside = (event) => {
  const picker = event.target.closest('.booking-date-picker')
  if (!picker && showCalendar.value) {
    showCalendar.value = false
  }
}

// 监听属性变化
watch(() => props.propertyId, () => {
  loadCalendarData()
}, { immediate: true })

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped>
.booking-date-picker {
  position: relative;
  width: 100%;
}

/* 日期头部 */
.date-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.3s;
}

.date-header:hover {
  border-color: #409eff;
}

.date-item {
  flex: 1;
}

.date-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.date-value {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
}

.date-value.placeholder {
  color: #c0c4cc;
}

.nights-info {
  padding: 0 16px;
  border-left: 1px solid #ebeef5;
  border-right: 1px solid #ebeef5;
}

.nights-count {
  font-size: 14px;
  color: #606266;
  white-space: nowrap;
}

/* 日历面板 */
.calendar-panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  left: auto;
  z-index: 1000;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 6px 30px rgba(0, 0, 0, 0.15);
  padding: 20px;
  min-width: 680px;
}

/* 月份导航 */
.calendar-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.month-titles {
  display: flex;
  gap: 100px;
}

.month-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

/* 双月日历容器 */
.calendars-container {
  display: flex;
  gap: 24px;
}

.calendar-month {
  flex: 1;
}

/* 星期头部 */
.weekday-header {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 8px;
}

.weekday {
  text-align: center;
  font-size: 13px;
  color: #909399;
  padding: 8px 0;
}

/* 日期网格 */
.days-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
}

.day-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 8px 4px;
  min-height: 52px;
  cursor: pointer;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.day-cell:hover:not(.empty):not(.disabled):not(.unavailable) {
  background-color: #f5f7fa;
}

.day-cell.empty {
  cursor: default;
}

.day-cell.disabled {
  cursor: not-allowed;
}

.day-cell.disabled .day-number {
  color: #c0c4cc;
}

.day-cell.unavailable .day-number {
  color: #c0c4cc;
  text-decoration: line-through;
}

.day-cell.today .day-number {
  color: #409eff;
  font-weight: 600;
}

.day-cell.selected,
.day-cell.check-in,
.day-cell.check-out {
  background-color: #409eff;
}

.day-cell.selected .day-number,
.day-cell.check-in .day-number,
.day-cell.check-out .day-number {
  color: #fff;
}

.day-cell.selected .day-price,
.day-cell.check-in .day-price,
.day-cell.check-out .day-price {
  color: rgba(255, 255, 255, 0.8);
}

.day-cell.in-range {
  background-color: #ecf5ff;
}

.day-number {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.day-price {
  font-size: 11px;
  color: #409eff;
  margin-top: 2px;
}

.day-unavailable {
  font-size: 10px;
  color: #f56c6c;
  margin-top: 2px;
}

/* 日历底部 */
.calendar-footer {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.footer-tips {
  font-size: 12px;
  color: #909399;
}

.footer-info {
  font-size: 14px;
  color: #409eff;
  font-weight: 500;
}

.footer-note {
  font-size: 12px;
  color: #c0c4cc;
}

/* 响应式 */
@media (max-width: 768px) {
  .calendar-panel {
    min-width: auto;
    width: max-content;
  }
  
  .calendars-container {
    flex-direction: column;
  }
  
  .month-titles {
    gap: 20px;
  }
}
</style>
