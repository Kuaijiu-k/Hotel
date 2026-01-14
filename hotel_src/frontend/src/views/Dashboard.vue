<template>
  <div class="dashboard-container">
    <el-card shadow="never" class="header-card">
      <h2>数据统计仪表盘</h2>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        format="YYYY-MM-DD"
        value-format="YYYY-MM-DD"
        @change="loadAllStatistics"
        style="margin-left: 20px"
      />
    </el-card>

    <!-- KPI卡片 -->
    <el-row :gutter="20" class="kpi-row">
      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-content">
            <div class="kpi-icon" style="background-color: #409eff">
              <el-icon :size="30"><TrendCharts /></el-icon>
            </div>
            <div class="kpi-info">
              <div class="kpi-label">入住率</div>
              <div class="kpi-value">{{ occupancyStats.occupancyRate || 0 }}%</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-content">
            <div class="kpi-icon" style="background-color: #67c23a">
              <el-icon :size="30"><Connection /></el-icon>
            </div>
            <div class="kpi-info">
              <div class="kpi-label">订单取消率</div>
              <div class="kpi-value">{{ cancellationStats.cancellationRate || 0 }}%</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-content">
            <div class="kpi-icon" style="background-color: #e6a23c">
              <el-icon :size="30"><Star /></el-icon>
            </div>
            <div class="kpi-info">
              <div class="kpi-label">好评率</div>
              <div class="kpi-value">{{ positiveRatingStats.positiveRatingRate || 0 }}%</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-content">
            <div class="kpi-icon" style="background-color: #f56c6c">
              <el-icon :size="30"><Document /></el-icon>
            </div>
            <div class="kpi-info">
              <div class="kpi-label">总订单数</div>
              <div class="kpi-value">{{ orderStats.totalOrders || 0 }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 详细统计 -->
    <el-row :gutter="20" class="detail-row">
      <!-- 入住率详情 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <h3>入住率统计</h3>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="总天数">
              {{ occupancyStats.totalDays || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="已入住天数">
              {{ occupancyStats.occupiedDays || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="入住率">
              <el-tag type="success">{{ occupancyStats.occupancyRate || 0 }}%</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="房源数量">
              {{ occupancyStats.propertyCount || 0 }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <!-- 取消率详情 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <h3>订单取消率统计</h3>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="总订单数">
              {{ cancellationStats.totalOrders || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="取消订单数">
              {{ cancellationStats.cancelledOrders || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="取消率" :span="2">
              <el-tag :type="cancellationStats.cancellationRate > 20 ? 'danger' : 'success'">
                {{ cancellationStats.cancellationRate || 0 }}%
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <!-- 好评率和订单统计 -->
    <el-row :gutter="20" class="detail-row">
      <!-- 好评率详情 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <h3>好评率统计</h3>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="总评论数">
              {{ positiveRatingStats.totalReviews || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="好评数">
              {{ positiveRatingStats.positiveReviews || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="好评率">
              <el-tag type="success">{{ positiveRatingStats.positiveRatingRate || 0 }}%</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="平均评分">
              <el-rate
                v-model="averageRatingStars"
                disabled
                show-score
                :score-template="positiveRatingStats.averageRating + ' 分'"
              />
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <!-- 订单统计详情 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>
            <h3>订单统计</h3>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="总订单">
              {{ orderStats.totalOrders || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="已完成">
              <el-tag type="success">{{ orderStats.completedOrders || 0 }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="已支付">
              <el-tag type="primary">{{ orderStats.paidOrders || 0 }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="已确认">
              <el-tag type="info">{{ orderStats.confirmedOrders || 0 }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="已取消">
              <el-tag type="danger">{{ orderStats.cancelledOrders || 0 }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="已退款">
              <el-tag type="warning">{{ orderStats.refundedOrders || 0 }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <!-- 入住量趋势表格 -->
    <el-row :gutter="20" class="detail-row">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center">
              <h3>入住量趋势</h3>
              <el-radio-group v-model="trendGranularity" @change="loadOccupancyTrend">
                <el-radio-button value="day">按日</el-radio-button>
                <el-radio-button value="month">按月</el-radio-button>
                <el-radio-button value="year">按年</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <el-table :data="trendData" stripe>
            <el-table-column prop="date" label="日期" width="200" />
            <el-table-column prop="count" label="订单数量">
              <template #default="{ row }">
                <el-tag>{{ row.count }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { TrendCharts, Connection, Star, Document } from '@element-plus/icons-vue'
import {
  getOccupancyRate,
  getCancellationRate,
  getPositiveRatingRate,
  getOrderStatistics,
  getOccupancyTrend
} from '@/api/statistics'

// 日期范围
const dateRange = ref([])

// 统计数据
const occupancyStats = ref({})
const cancellationStats = ref({})
const positiveRatingStats = ref({})
const orderStats = ref({})

// 趋势数据
const trendGranularity = ref('month')
const trendData = ref([])

// 计算平均评分星级（10分制转5星制）
const averageRatingStars = computed(() => {
  return positiveRatingStats.value.averageRating
    ? positiveRatingStats.value.averageRating / 2
    : 0
})

// 初始化日期范围（最近30天）
const initDateRange = () => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 30)
  
  const formatDate = (date) => {
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
  }
  
  dateRange.value = [formatDate(start), formatDate(end)]
}

// 加载入住率统计
const loadOccupancyRate = async () => {
  try {
    const res = await getOccupancyRate({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1]
    })
    if (res.code === 200) {
      occupancyStats.value = res.data
    }
  } catch (error) {
    console.error('加载入住率失败:', error)
  }
}

// 加载取消率统计
const loadCancellationRate = async () => {
  try {
    const res = await getCancellationRate({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1]
    })
    if (res.code === 200) {
      cancellationStats.value = res.data
    }
  } catch (error) {
    console.error('加载取消率失败:', error)
  }
}

// 加载好评率统计
const loadPositiveRatingRate = async () => {
  try {
    const res = await getPositiveRatingRate({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1]
    })
    if (res.code === 200) {
      positiveRatingStats.value = res.data
    }
  } catch (error) {
    console.error('加载好评率失败:', error)
  }
}

// 加载订单统计
const loadOrderStatistics = async () => {
  try {
    const res = await getOrderStatistics({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1]
    })
    if (res.code === 200) {
      orderStats.value = res.data
    }
  } catch (error) {
    console.error('加载订单统计失败:', error)
  }
}

// 加载入住量趋势
const loadOccupancyTrend = async () => {
  try {
    const res = await getOccupancyTrend({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1],
      granularity: trendGranularity.value
    })
    if (res.code === 200) {
      trendData.value = res.data.trendData || []
    }
  } catch (error) {
    console.error('加载趋势数据失败:', error)
  }
}

// 加载所有统计数据
const loadAllStatistics = async () => {
  if (!dateRange.value || dateRange.value.length !== 2) {
    ElMessage.warning('请选择日期范围')
    return
  }
  
  await Promise.all([
    loadOccupancyRate(),
    loadCancellationRate(),
    loadPositiveRatingRate(),
    loadOrderStatistics(),
    loadOccupancyTrend()
  ])
}

onMounted(() => {
  initDateRange()
  loadAllStatistics()
})
</script>

<style scoped>
.dashboard-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 60px);
}

.header-card {
  margin-bottom: 20px;
}

.header-card h2 {
  display: inline-block;
  margin: 0;
  font-size: 24px;
  font-weight: 600;
}

.kpi-row {
  margin-bottom: 20px;
}

.kpi-card {
  cursor: pointer;
  transition: transform 0.3s;
}

.kpi-card:hover {
  transform: translateY(-5px);
}

.kpi-content {
  display: flex;
  align-items: center;
}

.kpi-icon {
  width: 60px;
  height: 60px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  margin-right: 20px;
}

.kpi-info {
  flex: 1;
}

.kpi-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.kpi-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
}

.detail-row {
  margin-bottom: 20px;
}

.detail-row h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}
</style>
