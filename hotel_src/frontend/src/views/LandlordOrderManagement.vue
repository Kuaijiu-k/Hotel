<template>
  <div class="landlord-order-management">
    <el-card shadow="never" class="header-card">
      <h2>订单管理</h2>
      <p class="subtitle">管理您房源的所有预订订单</p>
    </el-card>
    
    <!-- 筛选区域 -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="订单状态">
          <el-select 
            v-model="searchForm.status" 
            placeholder="请选择状态" 
            clearable
            filterable
            @change="handleSearch"
          >
            <el-option label="待支付" :value="0" />
            <el-option label="已支付" :value="1" />
            <el-option label="已确认" :value="2" />
            <el-option label="已取消" :value="3" />
            <el-option label="已完成" :value="4" />
            <el-option label="已退款" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 订单列表 -->
    <el-table :data="orderList" border stripe v-loading="loading">
      <el-table-column prop="orderNo" label="订单编号" width="180" />
      <el-table-column label="房源信息" width="200">
        <template #default="{ row }">
          <div class="property-info">
            <div class="property-name">{{ row.propertyName || `房源ID: ${row.propertyId}` }}</div>
            <div class="property-address">{{ row.propertyCity }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="入住信息" width="200">
        <template #default="{ row }">
          <div>入住: {{ row.checkInDate }}</div>
          <div>退房: {{ row.checkOutDate }}</div>
          <div>{{ row.totalNights }}晚 · {{ row.guestCount }}人</div>
        </template>
      </el-table-column>
      <el-table-column label="客人信息" width="150">
        <template #default="{ row }">
          <div>{{ row.guestName }}</div>
          <div>{{ row.guestPhone }}</div>
        </template>
      </el-table-column>
      <el-table-column label="订单金额" width="120">
        <template #default="{ row }">
          <span style="color: #f56c6c; font-weight: 600; font-size: 16px">¥{{ row.totalAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="订单状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">
            {{ getStatusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="180">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="handleView(row)">查看</el-button>
          <el-button v-if="row.status === 1" size="small" type="success" @click="handleConfirm(row)">确认订单</el-button>
          <el-button v-if="row.status === 2" size="small" type="primary" @click="handleComplete(row)">完成订单</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      :current-page="pagination.page"
      :page-size="pagination.pageSize"
      :total="pagination.total"
      :page-sizes="[10, 20, 30, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="handlePageChange"
      @size-change="handleSizeChange"
      class="pagination"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderList, confirmOrder, completeOrder } from '@/api/order'

const router = useRouter()
const loading = ref(false)

const searchForm = reactive({
  status: null
})

const orderList = ref([])

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

// 获取订单列表（后端会自动根据房东ID过滤）
const fetchOrderList = async () => {
  loading.value = true
  try {
    const res = await getOrderList({
      page: pagination.page,
      pageSize: pagination.pageSize,
      ...searchForm
    })
    if (res.code === 200) {
      orderList.value = res.data.records || []
      pagination.total = res.data.total || 0
    }
  } catch (error) {
    ElMessage.error('获取订单列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  fetchOrderList()
}

// 重置
const handleReset = () => {
  searchForm.status = null
  handleSearch()
}

// 分页变化
const handlePageChange = (page) => {
  pagination.page = page
  fetchOrderList()
}

// 每页数量变化
const handleSizeChange = (size) => {
  pagination.pageSize = size
  pagination.page = 1
  fetchOrderList()
}

// 查看订单
const handleView = (row) => {
  router.push(`/orders/${row.id}`)
}

// 确认订单
const handleConfirm = async (row) => {
  try {
    await ElMessageBox.confirm('确认接受此订单？确认后客人将收到通知。', '确认订单', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const res = await confirmOrder(row.id)
    if (res.code === 200) {
      ElMessage.success('订单确认成功')
      fetchOrderList()
    } else {
      ElMessage.error(res.message || '订单确认失败')
    }
  } catch (error) {
    // 用户取消操作
  }
}

// 完成订单
const handleComplete = async (row) => {
  try {
    await ElMessageBox.confirm('确认客人已退租，将订单标记为已完成？', '完成订单', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    const res = await completeOrder(row.id)
    if (res.code === 200) {
      ElMessage.success('订单已完成')
      fetchOrderList()
    } else {
      ElMessage.error(res.message || '订单完成失败')
    }
  } catch (error) {
    // 用户取消操作
  }
}

// 获取状态类型
const getStatusType = (status) => {
  const types = { 
    0: 'warning',  // 待支付
    1: 'primary',  // 已支付（待确认）
    2: 'success',  // 已确认
    3: 'info',     // 已取消
    4: 'success',  // 已完成
    5: 'danger'    // 已退款
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = { 
    0: '待支付', 
    1: '已支付', 
    2: '已确认', 
    3: '已取消', 
    4: '已完成', 
    5: '已退款' 
  }
  return texts[status] || '未知'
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
  fetchOrderList()
})
</script>

<style scoped>
.landlord-order-management {
  padding: 20px;
}

.header-card {
  margin-bottom: 20px;
}

.header-card h2 {
  margin: 0 0 8px 0;
  color: #303133;
}

.header-card .subtitle {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.filter-card {
  margin-bottom: 20px;
}

.property-info {
  line-height: 1.6;
}

.property-name {
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}

.property-address {
  font-size: 12px;
  color: #909399;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

:deep(.el-table) {
  font-size: 14px;
}

:deep(.el-table th) {
  background-color: #f5f7fa !important;
  color: #606266;
  font-weight: 600;
}
</style>
