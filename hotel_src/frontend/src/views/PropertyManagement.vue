<template>
  <div class="property-management">
    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="房源名称">
          <el-input
            v-model="searchForm.name"
            placeholder="请输入房源名称"
            clearable
            @clear="handleSearch"
          />
        </el-form-item>
        
        <el-form-item label="城市">
          <el-input
            v-model="searchForm.city"
            placeholder="请输入城市"
            clearable
            @clear="handleSearch"
          />
        </el-form-item>
        
        <el-form-item label="状态">
          <el-select
            v-model="searchForm.status"
            placeholder="请选择状态"
            clearable
            filterable
            style="width: 150px"
            @change="handleSearch"
          >
            <el-option label="待审核" :value="0" />
            <el-option label="已上线" :value="1" />
            <el-option label="已下线" :value="2" />
            <el-option label="审核失败" :value="3" />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 房源列表区域 -->
    <el-card shadow="never" class="property-card">
      <template #header>
        <div class="card-header">
          <span>房源列表</span>
          <span class="total-count">共 {{ pagination.total }} 个房源</span>
        </div>
      </template>
      
      <div v-loading="loading" class="property-grid-wrapper">
        <div v-if="tableData.length === 0" class="empty-state">
          <el-empty description="暂无房源数据" />
        </div>
        <div v-else class="property-grid">
          <div v-for="property in tableData" :key="property.id" class="property-item">
            <div class="property-image">
              <img :src="getFirstImage(property.images)" :alt="property.name" />
              <el-tag :type="getStatusType(property.status)" class="status-tag">
                {{ getStatusText(property.status) }}
              </el-tag>
            </div>
            <div class="property-info">
              <h3 class="property-name" :title="property.name">{{ property.name }}</h3>
              <div class="property-location">
                <el-icon><Location /></el-icon>
                <span>{{ property.city }} · {{ property.district || property.address }}</span>
              </div>
              <div class="property-details">
                <span><el-icon><User /></el-icon> {{ property.capacity || property.maxGuests }}人</span>
                <span><el-icon><House /></el-icon> {{ property.roomCount || 1 }}间</span>
              </div>
              <div class="property-price">
                <span class="price">¥{{ property.basePrice || property.price }}</span>
                <span class="unit">/晚</span>
              </div>
              <div class="property-actions">
                <el-button size="small" @click="handleView(property)">查看</el-button>
                <el-button
                  v-if="property.status === 0 || property.status === 2"
                  type="success"
                  size="small"
                  @click="handleOnline(property)"
                >
                  上线
                </el-button>
                <el-button
                  v-if="property.status === 1"
                  type="warning"
                  size="small"
                  @click="handleOffline(property)"
                >
                  下线
                </el-button>
                <el-button
                  v-if="property.status === 0"
                  type="danger"
                  size="small"
                  @click="handleReject(property)"
                >
                  拒绝
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 分页 -->
      <el-pagination
        :current-page="pagination.page"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[12, 24, 36, 48]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
        class="pagination"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Location, User, House } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatDateTime } from '@/utils/format'

const router = useRouter()

// 状态
const loading = ref(false)

// 搜索表单
const searchForm = reactive({
  name: '',
  city: '',
  status: undefined
})

// 表格数据
const tableData = ref([])

// 分页
const pagination = reactive({
  page: 1,
  pageSize: 12,  // 3行 × 4列 = 12个
  total: 0
})

// 获取状态类型
const getStatusType = (status) => {
  const types = { 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = { 0: '待审核', 1: '已上线', 2: '已下线', 3: '审核失败' }
  return texts[status] || '未知'
}

// 获取首张图片
const getFirstImage = (images) => {
  if (!images) {
    return 'https://via.placeholder.com/300x200?text=No+Image'
  }
  try {
    const imageArray = typeof images === 'string' ? JSON.parse(images) : images
    return imageArray && imageArray.length > 0 
      ? imageArray[0] 
      : 'https://via.placeholder.com/300x200?text=No+Image'
  } catch (e) {
    return 'https://via.placeholder.com/300x200?text=No+Image'
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  loadPropertyList()
}

// 重置
const handleReset = () => {
  Object.assign(searchForm, {
    name: '',
    city: '',
    status: undefined
  })
  handleSearch()
}

// 加载房源列表
const loadPropertyList = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      pageSize: pagination.pageSize
    }
    
    // 添加筛选条件
    if (searchForm.name) {
      params.name = searchForm.name
    }
    if (searchForm.city) {
      params.city = searchForm.city
    }
    if (searchForm.status !== undefined && searchForm.status !== null && searchForm.status !== '') {
      params.status = searchForm.status
    }
    
    const res = await request.get('/api/admin/properties', { params })
    
    if (res.code === 200) {
      tableData.value = res.data?.records || res.data || []
      pagination.total = res.data?.total || tableData.value.length
    } else {
      ElMessage.error(res.message || '加载失败')
    }
  } catch (error) {
    console.error('加载房源列表失败:', error)
    ElMessage.error('加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 查看详情
const handleView = (row) => {
  router.push(`/properties/${row.id}`)
}

// 上线房源
const handleOnline = (row) => {
  ElMessageBox.confirm(`确定要上线房源"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'success'
  }).then(async () => {
    try {
      const res = await request.put(`/api/admin/properties/${row.id}/status`, {
        status: 1
      })
      if (res.code === 200) {
        ElMessage.success('上线成功')
        loadPropertyList()
      } else {
        ElMessage.error(res.message || '上线失败')
      }
    } catch (error) {
      console.error('上线房源失败:', error)
      ElMessage.error('上线失败，请稍后重试')
    }
  }).catch(() => {})
}

// 下线房源
const handleOffline = (row) => {
  ElMessageBox.confirm(`确定要下线房源"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      const res = await request.put(`/api/admin/properties/${row.id}/status`, {
        status: 2
      })
      if (res.code === 200) {
        ElMessage.success('下线成功')
        loadPropertyList()
      } else {
        ElMessage.error(res.message || '下线失败')
      }
    } catch (error) {
      console.error('下线房源失败:', error)
      ElMessage.error('下线失败，请稍后重试')
    }
  }).catch(() => {})
}

// 拒绝审核
const handleReject = (row) => {
  ElMessageBox.confirm(`确定要拒绝审核房源"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'danger'
  }).then(async () => {
    try {
      const res = await request.put(`/api/admin/properties/${row.id}/status`, {
        status: 3
      })
      if (res.code === 200) {
        ElMessage.success('已拒绝')
        loadPropertyList()
      } else {
        ElMessage.error(res.message || '操作失败')
      }
    } catch (error) {
      console.error('拒绝审核失败:', error)
      ElMessage.error('操作失败，请稍后重试')
    }
  }).catch(() => {})
}

// 分页处理
const handleSizeChange = (val) => {
  pagination.pageSize = val
  pagination.page = 1
  loadPropertyList()
}

const handlePageChange = (val) => {
  pagination.page = val
  loadPropertyList()
}

// 初始化
onMounted(() => {
  loadPropertyList()
})
</script>

<style scoped>
.property-management {
  padding: 24px;
  background-color: #f0f2f5;
  min-height: 100%;
}

.search-card,
.property-card {
  border-radius: 12px;
  margin-bottom: 20px;
}

.search-form {
  margin-bottom: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
}

.total-count {
  font-size: 14px;
  color: #909399;
  font-weight: normal;
}

/* 房源网格布局 */
.property-grid-wrapper {
  min-height: 400px;
}

.empty-state {
  padding: 60px 0;
}

.property-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);  /* 4列 */
  gap: 20px;
  margin-bottom: 20px;
}

.property-item {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.3s;
  cursor: pointer;
}

.property-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-4px);
}

.property-image {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
}

.property-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

.property-item:hover .property-image img {
  transform: scale(1.05);
}

.status-tag {
  position: absolute;
  top: 10px;
  right: 10px;
}

.property-info {
  padding: 15px;
}

.property-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 10px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.property-location {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
}

.property-location .el-icon {
  font-size: 14px;
}

.property-location span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.property-details {
  display: flex;
  gap: 15px;
  font-size: 14px;
  color: #606266;
  margin-bottom: 10px;
}

.property-details span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.property-details .el-icon {
  font-size: 14px;
}

.property-price {
  display: flex;
  align-items: baseline;
  margin-bottom: 15px;
}

.property-price .price {
  font-size: 22px;
  font-weight: 600;
  color: #f56c6c;
}

.property-price .unit {
  font-size: 14px;
  color: #909399;
  margin-left: 4px;
}

.property-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.property-actions .el-button {
  flex: 1;
  min-width: 60px;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0;
}
</style>