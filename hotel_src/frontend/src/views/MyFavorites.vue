<template>
  <div class="my-favorites morandi-theme">
    <div class="page-container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h2 class="page-title">我的收藏</h2>
        <p class="page-subtitle">您心仪的房源都在这里</p>
      </div>
      
      <div class="favorites-list" v-loading="loading">
        <el-empty v-if="!loading && favoriteList.length === 0" description="暂无收藏的房源" />
        
        <div class="property-grid">
          <div
            v-for="property in favoriteList"
            :key="property.id"
            class="property-card glass-card"
            @click="viewProperty(property.id)"
          >
            <!-- 图片区 -->
            <div class="card-image-wrap">
              <el-image
                :src="property.images?.[0] || '/placeholder.jpg'"
                fit="cover"
                class="property-image"
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon :size="40"><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <span v-if="property.status === 1" class="status-badge">可预订</span>
              <button class="remove-btn" @click.stop="removeFavorite(property.id)">
                <el-icon><Close /></el-icon>
              </button>
            </div>
            
            <!-- 信息区 -->
            <div class="property-info">
              <h3 class="property-name">{{ property.name }}</h3>
              <p class="property-location">
                <el-icon><Location /></el-icon>
                {{ property.city }} · {{ property.address }}
              </p>
              <p class="property-description">{{ property.description }}</p>
              
              <div class="property-tags">
                <span class="tag-item">{{ property.propertyType || '民宿' }}</span>
                <span class="tag-item">最多 {{ property.capacity || property.maxGuests }} 人</span>
              </div>
              
              <div class="property-footer">
                <div class="price">
                  <span class="price-value">￥{{ property.basePrice || property.price || 0 }}</span>
                  <span class="price-unit">/晚</span>
                </div>
                <el-button class="book-btn" @click.stop="bookNow(property.id)">
                  <el-icon><Ticket /></el-icon>
                  立即预订
                </el-button>
              </div>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination" v-if="total > 0">
          <el-pagination
            :current-page="currentPage"
            :page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
            @current-change="handlePageChange"
            background
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Location, Picture, Close, Ticket } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const favoriteList = ref([])
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)

// 获取当前用户的收藏存储key
const getFavoritesKey = () => {
  const userId = userStore.userInfo.id
  return `userFavorites_${userId}`
}

// 解析房源图片字段（处理字符串和数组两种格式）
const parsePropertyImages = (property) => {
  if (property.images && typeof property.images === 'string') {
    try {
      property.images = JSON.parse(property.images)
    } catch (e) {
      property.images = []
    }
  }
  return property
}

// 加载收藏列表
const loadFavoriteList = async () => {
  loading.value = true
  try {
    // 从 localStorage 读取当前用户的收藏数据
    const favoritesKey = getFavoritesKey()
    const saved = localStorage.getItem(favoritesKey)
    if (saved) {
      try {
        const allFavorites = JSON.parse(saved)
        // 解析每个房源的images字段
        const parsedFavorites = allFavorites.map(parsePropertyImages)
        // 分页处理
        total.value = parsedFavorites.length
        const start = (currentPage.value - 1) * pageSize.value
        const end = start + pageSize.value
        favoriteList.value = parsedFavorites.slice(start, end)
      } catch (e) {
        favoriteList.value = []
        total.value = 0
      }
    } else {
      favoriteList.value = []
      total.value = 0
    }
  } catch (error) {
    console.error('加载收藏列表失败:', error)
    ElMessage.error('加载收藏列表失败')
  } finally {
    loading.value = false
  }
}

// 查看房源详情
const viewProperty = (propertyId) => {
  router.push(`/property/${propertyId}`)
}

// 立即预订
const bookNow = (propertyId) => {
  router.push({
    path: '/booking',
    query: { propertyId }
  })
}

// 移除收藏
const removeFavorite = async (propertyId) => {
  try {
    await ElMessageBox.confirm('确定要取消收藏该房源吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    // 从 localStorage 中移除当前用户的收藏
    const favoritesKey = getFavoritesKey()
    const saved = localStorage.getItem(favoritesKey)
    if (saved) {
      try {
        const allFavorites = JSON.parse(saved)
        const filteredFavorites = allFavorites.filter(fav => fav.id !== propertyId)
        localStorage.setItem(favoritesKey, JSON.stringify(filteredFavorites))
        
        ElMessage.success('已取消收藏')
        loadFavoriteList()
      } catch (e) {
        ElMessage.error('取消收藏失败')
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消收藏失败:', error)
      ElMessage.error('取消收藏失败')
    }
  }
}

// 分页变化
const handlePageChange = (page) => {
  currentPage.value = page
  loadFavoriteList()
}

onMounted(() => {
  loadFavoriteList()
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

.my-favorites {
  background-color: var(--m-bg);
  min-height: 100vh;
}

.page-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 30px 60px;
}

/* 页面标题 */
.page-header {
  margin-bottom: 35px;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin: 0 0 8px 0;
}

.page-subtitle {
  font-size: 15px;
  color: var(--m-text-light);
  margin: 0;
}

/* 房源网格 */
.property-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 28px;
  margin-bottom: 40px;
}

/* 房源卡片 */
.glass-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 10px 30px rgba(109, 106, 133, 0.08);
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.glass-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 25px 50px rgba(109, 106, 133, 0.15);
}

/* 图片区 */
.card-image-wrap {
  position: relative;
  overflow: hidden;
}

.property-image {
  width: 100%;
  height: 220px;
  display: block;
  transition: transform 0.4s ease;
}

.glass-card:hover .property-image {
  transform: scale(1.05);
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: var(--m-bg);
  color: var(--m-purple-mid);
}

.status-badge {
  position: absolute;
  top: 14px;
  right: 14px;
  background: rgba(103, 194, 58, 0.9);
  color: #fff;
  padding: 5px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.remove-btn {
  position: absolute;
  top: 14px;
  left: 14px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--m-text-light);
  transition: all 0.25s ease;
}

.remove-btn:hover {
  background: rgba(245, 108, 108, 0.15);
  color: #e45656;
}

/* 信息区 */
.property-info {
  padding: 22px;
}

.property-name {
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 10px 0;
  color: var(--m-purple-dark);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.property-location {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--m-text-light);
  font-size: 13px;
  margin: 0 0 10px 0;
}

.property-location .el-icon {
  color: var(--m-purple-mid);
}

.property-description {
  color: var(--m-text-light);
  font-size: 13px;
  line-height: 1.6;
  margin: 0 0 15px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.property-tags {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 18px;
}

.tag-item {
  background: rgba(146, 141, 171, 0.1);
  color: var(--m-purple-dark);
  padding: 5px 12px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
}

.property-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 18px;
  border-top: 1px solid rgba(146, 141, 171, 0.1);
}

.price {
  display: flex;
  align-items: baseline;
}

.price-value {
  font-size: 26px;
  color: var(--m-purple-dark);
  font-weight: 700;
  font-family: 'Georgia', serif;
}

.price-unit {
  font-size: 14px;
  color: var(--m-text-light);
  margin-left: 4px;
}

.book-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
  border-radius: 12px !important;
  color: #fff !important;
  padding: 10px 20px !important;
  font-size: 14px !important;
  font-weight: 500 !important;
  transition: all 0.3s ease;
}

.book-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 18px rgba(109, 106, 133, 0.3);
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 40px;
}

.pagination :deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: var(--m-purple-mid);
}

/* 响应式 */
@media (max-width: 768px) {
  .property-grid {
    grid-template-columns: 1fr;
  }
}
</style>
