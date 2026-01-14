<template>
  <div class="order-management">
    <h2>订单管理</h2>
    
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
    <el-table :data="orderList" border stripe style="margin-top: 20px">
      <el-table-column prop="orderNo" label="订单编号" width="180" />
      <el-table-column label="房源信息" width="200">
        <template #default="{ row }">
          <div>ID: {{ row.propertyId }}</div>
        </template>
      </el-table-column>
      <el-table-column label="入住日期" width="120">
        <template #default="{ row }">
          {{ row.checkInDate }}
        </template>
      </el-table-column>
      <el-table-column label="退房日期" width="120">
        <template #default="{ row }">
          {{ row.checkOutDate }}
        </template>
      </el-table-column>
      <el-table-column prop="totalNights" label="入住晚数" width="100" />
      <el-table-column label="订单金额" width="120">
        <template #default="{ row }">
          <span style="color: #f56c6c; font-weight: 600">¥{{ row.totalAmount }}</span>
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
          <el-button v-if="row.status === 0 || row.status === 1" size="small" type="danger" @click="handleCancel(row)">取消</el-button>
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
import { getOrderList, cancelOrder, confirmOrder, completeOrder } from '@/api/order'

const router = useRouter()

const searchForm = reactive({
  status: null
})

const orderList = ref([])

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

// 获取订单列表
const fetchOrderList = async () => {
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

// 取消订单
const handleCancel = async (row) => {
  try {
    await ElMessageBox.prompt('请输入取消原因', '取消订单', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPattern: /.+/,
      inputErrorMessage: '请输入取消原因'
    })
      .then(async ({ value }) => {
        const res = await cancelOrder(row.id, { reason: value })
        if (res.code === 200) {
          ElMessage.success('订单取消成功')
          fetchOrderList()
        } else {
          ElMessage.error(res.message || '订单取消失败')
        }
      })
  } catch (error) {
    // 用户取消操作
  }
}

// 确认订单
const handleConfirm = async (row) => {
  try {
    await ElMessageBox.confirm('确认后订单将进入已确认状态，是否继续？', '确认订单', {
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
  const types = { 0: 'warning', 1: 'success', 2: 'success', 3: 'info', 4: 'success', 5: 'danger' }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = { 0: '待支付', 1: '已支付', 2: '已确认', 3: '已取消', 4: '已完成', 5: '已退款' }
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
.order-management {
  padding: 20px;
}

.filter-card {
  margin-bottom: 20px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>