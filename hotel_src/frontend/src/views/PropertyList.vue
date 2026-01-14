<template>
  <div class="property-list">
    <!-- 搜索筛选区 -->
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="房源名称">
          <el-input 
            v-model="searchForm.name" 
            placeholder="请输入房源名称" 
            clearable 
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item label="城市">
          <el-select 
            v-model="searchForm.city" 
            placeholder="请选择或输入城市" 
            clearable
            filterable
            no-match-text="该城市不存在"
            no-data-text="暂无城市数据"
            @change="handleSearch"
          >
            <el-option v-for="city in cityList" :key="city" :label="city" :value="city" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select 
            v-model="searchForm.status" 
            placeholder="请选择状态" 
            clearable
            filterable
            @change="handleSearch"
          >
            <el-option label="待审核" :value="0" />
            <el-option label="已上线" :value="1" />
            <el-option label="已下线" :value="2" />
            <el-option label="审核失败" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
          <el-button type="success" @click="handleCreate">新增房源</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 房源列表 -->
    <el-card shadow="never" class="property-card">
      <template #header>
        <div class="card-header">
          <span>我的房源</span>
          <span class="total-count">共 {{ pagination.total }} 个房源</span>
        </div>
      </template>

      <div class="property-grid-wrapper">
        <div v-if="propertyList.length === 0" class="empty-state">
          <el-empty description="暂无房源数据" />
        </div>
        <div v-else class="property-grid">
          <div v-for="property in propertyList" :key="property.id" class="property-item">
            <div class="property-image">
              <img :src="getPropertyImage(property)" :alt="property.name" />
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
                <el-button size="small" @click="handleView(property.id)">查看</el-button>
                <el-button size="small" type="primary" @click="handleEdit(property.id)">编辑</el-button>
                <el-button size="small" type="danger" @click="handleDelete(property.id)">删除</el-button>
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
        @current-change="handleCurrentChange"
        class="pagination"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Location, User, House } from '@element-plus/icons-vue'
import { getPropertyList, deleteProperty, getCityList } from '@/api/property'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

// 搜索表单
const searchForm = reactive({
  name: '',
  city: '',
  status: null
})

// 城市列表
const cityList = ref([
  '北京', '上海', '广州', '深圳', '成都', '杭州', '重庆', '西安',
  '武汉', '苏州', '郑州', '南京', '天津', '长沙', '东莞', '宁波',
  '佛山', '合肥', '青岛', '昆明', '沈阳', '大连', '厦门', '长春',
  '哈尔滨', '福州', '无锡', '济南', '南昌', '贵阳', '南宁', '兰州',
  '海口', '石家庄', '太原', '乌鲁木齐', '拉萨', '银川', '呼和浩特', '西宁',
  '三亚', '桂林', '丽江', '大理', '香格里拉', '九寨沟', '张家界', '黄山',
  '泰山', '峨眉山', '普陀山', '五台山', '庐山', '武夷山', '千岛湖', '乌镇',
  '凤凰古城', '平遥古城', '婺源', '周庄', '同里', '西塘', '南浔', '甪直'
])

// 房源列表
const propertyList = ref([])

// 分页
const pagination = reactive({
  page: 1,
  pageSize: 12,  // 3行 × 4列 = 12个
  total: 0
})

// 获取房源列表
const fetchPropertyList = async () => {
  try {
    const res = await getPropertyList({
      page: pagination.page,
      pageSize: pagination.pageSize,
      ...searchForm
    })
    if (res.code === 200) {
      propertyList.value = res.data.records || []
      pagination.total = res.data.total || 0
    }
  } catch (error) {
    ElMessage.error('获取房源列表失败')
  }
}

// 获取城市列表
const fetchCityList = async () => {
  try {
    const res = await getCityList()
    if (res.code === 200) {
      cityList.value = res.data || []
    }
  } catch (error) {
    console.error('获取城市列表失败', error)
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  fetchPropertyList()
}

// 重置
const handleReset = () => {
  searchForm.name = ''
  searchForm.city = ''
  searchForm.status = null
  handleSearch()
}

// 新增房源
const handleCreate = () => {
  router.push('/properties/create')
}

// 查看详情
const handleView = (id) => {
  router.push(`/properties/${id}`)
}

// 编辑
const handleEdit = (id) => {
  router.push(`/properties/${id}/edit`)
}

// 删除
const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该房源吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await deleteProperty(id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      // 重新加载房源列表，保持当前页面
      fetchPropertyList()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 分页大小变化
const handleSizeChange = (val) => {
  pagination.pageSize = val
  fetchPropertyList()
}

// 当前页变化
const handleCurrentChange = (val) => {
  pagination.page = val
  fetchPropertyList()
}

// 获取房源图片
const getPropertyImage = (property) => {
  if (property.images) {
    try {
      const images = JSON.parse(property.images)
      return images[0] || '/placeholder.jpg'
    } catch (e) {
      return '/placeholder.jpg'
    }
  }
  return '/placeholder.jpg'
}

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

onMounted(() => {
  fetchPropertyList()
})
</script>

<style scoped>
.property-list {
  padding: 24px;
  background-color: #f0f2f5;
  min-height: 100%;
}

.search-card,
.property-card {
  border-radius: 12px;
  margin-bottom: 20px;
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
