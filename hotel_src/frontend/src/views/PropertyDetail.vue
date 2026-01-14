<template>
  <div class="property-detail">
    <el-page-header @back="goBack" title="返回">
      <template #content>
        <span class="page-title">房源详情</span>
      </template>
    </el-page-header>

    <el-card v-if="property" class="detail-card">
      <!-- 图片展示 -->
      <div class="image-gallery">
        <el-carousel v-if="propertyImages.length > 0" height="300px" :interval="5000" indicator-position="inside">
          <el-carousel-item v-for="(images, index) in imagePairs" :key="index">
            <div class="image-pair">
              <img v-for="(image, idx) in images" :key="idx" :src="image" class="carousel-image" />
            </div>
          </el-carousel-item>
        </el-carousel>
        <div v-else class="no-image">暂无图片</div>
      </div>

      <!-- 基本信息 -->
      <div class="property-header">
        <h1>{{ property.name }}</h1>
        <el-tag :type="getStatusType(property.status)">
          {{ getStatusText(property.status) }}
        </el-tag>
      </div>

      <div class="property-meta">
        <div class="meta-item">
          <el-icon><Location /></el-icon>
          <span>{{ property.city }} {{ property.district }} - {{ property.address }}</span>
        </div>
        <div class="meta-item">
          <el-icon><User /></el-icon>
          <span>可住 {{ property.capacity }} 人</span>
        </div>
        <div class="meta-item">
          <el-icon><House /></el-icon>
          <span>{{ property.roomCount }} 间房 / {{ property.bedroomCount }} 间卧室 / {{ property.bathroomCount }} 间浴室</span>
        </div>
      </div>

      <!-- 价格信息 -->
      <el-divider />
      <div class="price-info">
        <div class="price-item">
          <span class="label">基础价格:</span>
          <span class="value">¥{{ property.basePrice }}/晚</span>
        </div>
        <div class="price-item">
          <span class="label">清洁费:</span>
          <span class="value">¥{{ property.cleaningFee }}</span>
        </div>
        <div class="price-item">
          <span class="label">服务费:</span>
          <span class="value">¥{{ property.serviceFee }}</span>
        </div>
        <div class="price-item">
          <span class="label">最少入住:</span>
          <span class="value">{{ property.minStay }} 晚</span>
        </div>
        <div class="price-item">
          <span class="label">最多入住:</span>
          <span class="value">{{ property.maxStay }} 晚</span>
        </div>
      </div>

      <!-- 房源描述 -->
      <el-divider />
      <div class="landlord-info">
        <h3>房东信息</h3>
        <div class="info-row">
          <span class="label">房东姓名:</span>
          <span class="value">{{ property.landlordName || '未填写' }}</span>
        </div>
        <div class="info-row">
          <span class="label">联系方式:</span>
          <span class="value">{{ property.landlordPhone || '未填写' }}</span>
        </div>
      </div>

      <!-- 房源描述 -->
      <el-divider />
      <div class="description-section">
        <h3>房源描述</h3>
        <p>{{ property.description }}</p>
      </div>

      <!-- 设施列表 -->
      <el-divider />
      <div class="facilities-section">
        <h3>房源设施</h3>
        <el-row :gutter="20">
          <el-col v-for="facility in propertyFacilities" :key="facility" :span="6">
            <div class="facility-item">
              <el-icon><Check /></el-icon>
              <span>{{ facility }}</span>
            </div>
          </el-col>
        </el-row>
      </div>

      <!-- 房态日历 -->
      <el-divider />
      <PropertyCalendar :property-id="Number(route.params.id)" />

      <!-- 操作按钮 -->
      <el-divider />
      <div class="actions">
      </div>
    </el-card>

    <el-card v-else class="loading-card">
      <el-skeleton :rows="10" animated />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Location, User, House, Check } from '@element-plus/icons-vue'
import { getPropertyDetail, deleteProperty } from '@/api/property'
import PropertyCalendar from '@/components/PropertyCalendar.vue'

const route = useRoute()
const router = useRouter()

const property = ref(null)

// 图片列表
const propertyImages = computed(() => {
  if (property.value && property.value.images) {
    try {
      return JSON.parse(property.value.images)
    } catch (e) {
      return []
    }
  }
  return []
})

// 设施列表
const propertyFacilities = computed(() => {
  if (property.value && property.value.facilities) {
    try {
      return JSON.parse(property.value.facilities)
    } catch (e) {
      return []
    }
  }
  return []
})

// 图片分组（每组两张）
const imagePairs = computed(() => {
  const pairs = []
  for (let i = 0; i < propertyImages.value.length; i += 2) {
    pairs.push(propertyImages.value.slice(i, i + 2))
  }
  return pairs
})

// 获取房源详情
const fetchPropertyDetail = async () => {
  try {
    const res = await getPropertyDetail(route.params.id)
    if (res.code === 200) {
      property.value = res.data
    } else {
      ElMessage.error(res.message || '获取房源详情失败')
    }
  } catch (error) {
    ElMessage.error('获取房源详情失败')
  }
}

// 返回
const goBack = () => {
  router.back()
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
  fetchPropertyDetail()
})
</script>

<style scoped>
.property-detail {
  padding: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
}

.detail-card {
  margin-top: 20px;
}

.image-gallery {
  margin-bottom: 20px;
}

.image-pair {
  display: flex;
  gap: 10px;
  height: 100%;
}

.carousel-image {
  flex: 1;
  height: 300px;
  object-fit: cover;
  border-radius: 8px;
}

.no-image {
  width: 100%;
  height: 300px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f5f5f5;
  color: #999;
  font-size: 16px;
}

.property-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.property-header h1 {
  margin: 0;
  font-size: 28px;
  font-weight: 600;
}

.property-meta {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.meta-item {
  display: flex;
  align-items: center;
  color: #666;
  font-size: 15px;
}

.meta-item .el-icon {
  margin-right: 8px;
  font-size: 18px;
}

.price-info {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 15px;
}

.price-item {
  display: flex;
  justify-content: space-between;
  padding: 10px;
  background-color: #f8f9fa;
  border-radius: 4px;
}

.price-item .label {
  color: #666;
  font-size: 14px;
}

.price-item .value {
  color: #333;
  font-size: 16px;
  font-weight: 600;
}

.description-section h3,
.facilities-section h3,
.landlord-info h3 {
  margin-bottom: 15px;
  font-size: 20px;
  font-weight: 600;
}

.landlord-info .info-row {
  display: flex;
  padding: 8px 0;
  font-size: 15px;
}

.landlord-info .label {
  color: #666;
  min-width: 100px;
  font-weight: 500;
}

.landlord-info .value {
  color: #333;
  font-weight: 600;
}

.description-section p {
  color: #666;
  line-height: 1.8;
  font-size: 15px;
}

.facility-item {
  display: flex;
  align-items: center;
  padding: 8px 0;
  color: #333;
}

.facility-item .el-icon {
  margin-right: 8px;
  color: #67c23a;
}

.actions {
  display: flex;
  gap: 10px;
  justify-content: center;
}

.loading-card {
  margin-top: 20px;
}
</style>
