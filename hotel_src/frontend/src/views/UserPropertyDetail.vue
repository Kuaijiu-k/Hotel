<template>
  <div class="property-detail-page morandi-theme">
    <!-- 顶部透明导航 -->
    <div class="glass-header">
      <el-button @click="router.back()" :icon="ArrowLeft" text class="back-btn">返回探索</el-button>
      <div class="header-right-actions">
        <el-button 
          circle 
          :icon="isFavorite ? StarFilled : Star" 
          :class="{ 'is-favorite': isFavorite }"
          @click="toggleFavorite" 
        />
      </div>
    </div>

    <div class="detail-wrapper" v-loading="loading">
      <div v-if="property" class="content-layout">
        
        <!-- 相册容器 -->
        <div class="gallery-container">
          <el-carousel height="550px" :interval="5000" indicator-position="none" class="modern-carousel">
            <el-carousel-item v-for="(image, index) in propertyImages" :key="index">
              <el-image :src="image" fit="cover" class="carousel-img">
                <template #error>
                  <div class="image-error">
                    <el-icon :size="60"><Picture /></el-icon>
                    <p>图片加载失败</p>
                  </div>
                </template>
              </el-image>
            </el-carousel-item>
          </el-carousel>
          <div class="image-count-badge">
            <el-icon><Picture /></el-icon>
            <span>{{ propertyImages.length }} 张图片</span>
          </div>
        </div>

        <!-- 信息网格布局 -->
        <div class="info-grid">
          <!-- 左侧主信息区 -->
          <div class="info-main">
            <!-- 标题区域 -->
            <div class="title-section">
              <h1 class="main-title">{{ property.name }}</h1>
              <div class="location-tag">
                <el-icon><Location /></el-icon>
                {{ property.city }} · {{ property.address }}
              </div>
            </div>

            <!-- 标签行 -->
            <div class="tags-row">
              <span class="m-badge" v-if="property.status === 1">可预订</span>
              <span class="m-badge">{{ property.propertyType || '精选整间' }}</span>
              <span class="m-badge">最多入住 {{ property.capacity || property.maxGuests }} 人</span>
              <span class="m-badge">{{ property.roomCount || 1 }} 间房</span>
            </div>

            <el-divider />

            <!-- 房源介绍 -->
            <div class="detail-block">
              <h3 class="block-title">房源介绍</h3>
              <div class="description-content">
                {{ property.description || '房东暂未填写房源介绍，期待您的入住体验~' }}
              </div>
            </div>

            <el-divider />

            <!-- 生活设施 -->
            <div class="detail-block">
              <h3 class="block-title">生活设施</h3>
              <div class="facility-icons-grid">
                <div v-for="facility in facilities" :key="facility" class="f-icon-item">
                  <el-icon class="active"><Check /></el-icon>
                  <span>{{ facility }}</span>
                </div>
                <div v-if="facilities.length === 0" class="no-facilities">
                  暂无设施信息
                </div>
              </div>
            </div>

            <el-divider />

            <!-- 房东信息 -->
            <div class="detail-block">
              <h3 class="block-title">房东信息</h3>
              <div class="landlord-card">
                <div class="landlord-avatar">
                  <el-avatar :size="56">{{ (property.landlordName || '房').charAt(0) }}</el-avatar>
                </div>
                <div class="landlord-info">
                  <div class="landlord-name">{{ property.landlordName || '未填写' }}</div>
                  <div class="landlord-phone">
                    <el-icon><Phone /></el-icon>
                    {{ property.landlordPhone || '未填写' }}
                  </div>
                </div>
              </div>
            </div>

            <el-divider />

            <!-- 用户评价 -->
            <div class="detail-block">
              <h3 class="block-title">用户评价</h3>
              <div class="rating-overview-morandi">
                <div class="rating-main-score">
                  <div class="score-circle">
                    <span class="score-number">{{ overallScore }}</span>
                    <span class="score-label">综合评分</span>
                  </div>
                  <el-rate
                    v-model="starRating"
                    disabled
                    show-score
                    text-color="#6D6A85"
                    score-template="{value} 星"
                  />
                </div>
                <div class="rating-bars">
                  <div class="rating-bar-item">
                    <span class="bar-label">服务评分</span>
                    <el-progress :percentage="serviceScore * 10" :stroke-width="8" color="#928DAB" :show-text="false" />
                    <span class="bar-score">{{ serviceScore }}</span>
                  </div>
                  <div class="rating-bar-item">
                    <span class="bar-label">清洁评分</span>
                    <el-progress :percentage="cleanlinessScore * 10" :stroke-width="8" color="#B8A9C9" :show-text="false" />
                    <span class="bar-score">{{ cleanlinessScore }}</span>
                  </div>
                </div>
              </div>
            </div>

            <el-divider />

            <!-- 用户评论 -->
            <div class="detail-block">
              <h3 class="block-title">用户评论 ({{ reviewTotal }})</h3>
              <div class="reviews-container-morandi" v-loading="reviewsLoading">
                <div v-if="allReviews.length === 0 && !reviewsLoading" class="no-reviews">
                  <el-empty description="暂无评论" :image-size="80" />
                </div>
                <div v-else class="review-list-morandi">
                  <div v-for="review in allReviews" :key="review.id" class="review-item-morandi">
                    <div class="review-header">
                      <el-avatar :size="44" :src="review.userAvatar || defaultAvatar">
                        {{ review.userName?.charAt(0) || 'U' }}
                      </el-avatar>
                      <div class="review-user-info">
                        <div class="review-user-name">{{ review.userName || '匿名用户' }}</div>
                        <div class="review-date">{{ formatDate(review.createdAt) }}</div>
                      </div>
                      <el-rate 
                        :model-value="getStarRating(review.overallRating || review.rating)" 
                        disabled 
                        size="small" 
                      />
                    </div>
                    <div class="review-content">
                      {{ review.comment || review.content || '暂无评论内容' }}
                    </div>
                    <div v-if="review.images && parseImages(review.images).length > 0" class="review-images">
                      <el-image
                        v-for="(img, idx) in parseImages(review.images).slice(0, 3)"
                        :key="idx"
                        :src="img"
                        :preview-src-list="parseImages(review.images)"
                        fit="cover"
                        class="review-img"
                      />
                    </div>
                    <div v-if="review.replyContent" class="review-reply-morandi">
                      <div class="reply-header">
                        <span class="reply-label">房东回复:</span>
                      </div>
                      <div class="reply-content">{{ review.replyContent }}</div>
                    </div>
                  </div>
                </div>
                <!-- 分页 -->
                <div v-if="reviewTotal > reviewPageSize" class="review-pagination">
                  <el-pagination
                    :current-page="reviewCurrentPage"
                    :page-size="reviewPageSize"
                    :total="reviewTotal"
                    layout="prev, pager, next"
                    @current-change="handleReviewPageChange"
                  />
                </div>
              </div>
            </div>

            <el-divider />

            <!-- 入住规则 -->
            <div class="detail-block">
              <h3 class="block-title">入住规则</h3>
              <div class="rules-grid">
                <div class="rule-item">
                  <el-icon><Calendar /></el-icon>
                  <div class="rule-content">
                    <span class="rule-label">最少入住</span>
                    <span class="rule-value">{{ property.minStay || 1 }} 天</span>
                  </div>
                </div>
                <div class="rule-item">
                  <el-icon><Calendar /></el-icon>
                  <div class="rule-content">
                    <span class="rule-label">最多入住</span>
                    <span class="rule-value">{{ property.maxStay || '不限' }}</span>
                  </div>
                </div>
                <div class="rule-item">
                  <el-icon><InfoFilled /></el-icon>
                  <div class="rule-content">
                    <span class="rule-label">退订政策</span>
                    <span class="rule-value">请联系房东确认</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 右侧预订卡片 -->
          <div class="booking-sidebar">
            <div class="glass-booking-card">
              <!-- 价格头部 -->
              <div class="price-header">
                <span class="currency">￥</span>
                <span class="amount">{{ property.basePrice || property.price }}</span>
                <span class="unit">/ 晚</span>
              </div>
              
              <!-- 预订表单 -->
              <div class="booking-form">
                <!-- 日期选择 -->
                <div class="date-picker-box">
                  <BookingDatePicker
                    v-model="dateRange"
                    :property-id="property.id"
                    :base-price="property.basePrice || property.price"
                    @change="onDateChange"
                  />
                </div>
                
                <!-- 入住人数 -->
                <div class="guest-selector">
                  <span class="guest-label">入住人数</span>
                  <el-input-number 
                    v-model="bookingForm.guestCount" 
                    :min="1" 
                    :max="property.capacity || property.maxGuests"
                    size="large"
                  />
                </div>

                <!-- 价格详情 -->
                <div class="price-detail-box">
                  <div v-if="priceLoading" class="price-loading">
                    <el-icon class="is-loading"><Loading /></el-icon>
                    <span>计算中...</span>
                  </div>
                  <template v-else-if="nights > 0">
                    <div class="price-row">
                      <span>住宿费 × {{ nights }}晚</span>
                      <span>￥{{ priceInfo.baseAmount || totalPrice }}</span>
                    </div>
                    <el-divider />
                    <div class="price-row total">
                      <span>总计</span>
                      <span class="total-price">￥{{ priceInfo.totalAmount || totalPrice }}</span>
                    </div>
                  </template>
                  <div v-else class="price-placeholder">请选择入住日期</div>
                </div>

                <!-- 房态不可用提示 -->
                <el-alert 
                  v-if="!isAvailable && nights > 0" 
                  title="所选日期不可用" 
                  type="warning" 
                  :closable="false"
                  class="availability-alert"
                />

                <!-- 预订按钮 -->
                <el-button 
                  type="primary" 
                  class="main-action-btn" 
                  @click="handleBooking"
                  :disabled="!canBook || !isAvailable"
                  :loading="priceLoading"
                >
                  {{ !isAvailable && nights > 0 ? '日期不可用' : '立即开启旅程' }}
                </el-button>
              </div>
              <p class="booking-hint">预订前请仔细阅读入住须知</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  ArrowLeft, 
  Star, 
  Picture, 
  StarFilled, 
  User, 
  House, 
  Location, 
  Check,
  InfoFilled,
  ChatDotRound,
  Loading,
  Phone,
  Calendar
} from '@element-plus/icons-vue'
import { getPropertyDetail } from '@/api/property'
import { getPropertyReviews, getPropertyRatingStatistics } from '@/api/review'
import { calculatePrice, checkAvailability } from '@/api/order'
import { useUserStore } from '@/stores/user'
import BookingDatePicker from '@/components/BookingDatePicker.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const property = ref(null)
const isFavorite = ref(false)

// 评分数据
const overallScore = ref(0)
const serviceScore = ref(0)
const cleanlinessScore = ref(0)
const facilitiesScore = ref(0)
const locationScore = ref(0)
const starRating = ref(0)

const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

// 评论数据
 const reviews = ref([])
const allReviews = ref([]) // 当前页的评论
const reviewTotal = ref(0)
const reviewsLoading = ref(false)
const reviewCurrentPage = ref(1)
const reviewPageSize = ref(8) // 每页显示8条

// 获取当前用户的收藏存储key
const getFavoritesKey = () => {
  const userId = userStore.userInfo.id
  return `userFavorites_${userId}`
}

// 检查是否已收藏
const checkFavorite = () => {
  const favoritesKey = getFavoritesKey()
  const saved = localStorage.getItem(favoritesKey)
  if (saved && property.value) {
    try {
      const favorites = JSON.parse(saved)
      isFavorite.value = favorites.some(fav => fav.id === property.value.id)
    } catch (e) {
      isFavorite.value = false
    }
  }
}

// 切换收藏状态
const toggleFavorite = () => {
  if (!property.value) return
  
  const favoritesKey = getFavoritesKey()
  const saved = localStorage.getItem(favoritesKey)
  let favorites = []
  
  if (saved) {
    try {
      favorites = JSON.parse(saved)
    } catch (e) {
      favorites = []
    }
  }
  
  const index = favorites.findIndex(fav => fav.id === property.value.id)
  
  if (index > -1) {
    // 已收藏，移除
    favorites.splice(index, 1)
    isFavorite.value = false
    ElMessage.success('已取消收藏')
  } else {
    // 未收藏，添加
    favorites.push(property.value)
    isFavorite.value = true
    ElMessage.success('收藏成功')
  }
  
  localStorage.setItem(favoritesKey, JSON.stringify(favorites))
}

// 预订表单
const bookingForm = reactive({
  checkInDate: route.query.checkInDate || '',
  checkOutDate: route.query.checkOutDate || '',
  guestCount: parseInt(route.query.guestCount) || 2
})

// 日期范围（用于日期选择器组件）
const dateRange = computed({
  get: () => ({
    checkInDate: bookingForm.checkInDate,
    checkOutDate: bookingForm.checkOutDate
  }),
  set: (val) => {
    bookingForm.checkInDate = val.checkInDate
    bookingForm.checkOutDate = val.checkOutDate
  }
})

// 日期变更回调
const onDateChange = (dates) => {
  bookingForm.checkInDate = dates.checkInDate
  bookingForm.checkOutDate = dates.checkOutDate
}

// 价格信息
const priceInfo = reactive({
  nights: 0,
  baseAmount: 0,
  cleaningFee: 0,
  serviceFee: 0,
  totalAmount: 0
})
const priceLoading = ref(false)
const isAvailable = ref(true)

// 房源图片
const propertyImages = computed(() => {
  if (!property.value?.images || property.value.images.length === 0) {
    return ['/placeholder.jpg']
  }
  return property.value.images
})

// 设施列表（示例）
const facilities = ref([
  'WiFi', '空调', '热水', '厨房', '洗衣机', '电视', '停车位'
])

// 计算入住天数
const nights = computed(() => {
  if (!bookingForm.checkInDate || !bookingForm.checkOutDate) return 0
  const start = new Date(bookingForm.checkInDate)
  const end = new Date(bookingForm.checkOutDate)
  return Math.ceil((end - start) / (1000 * 60 * 60 * 24))
})

// 计算总价
const totalPrice = computed(() => {
  if (!property.value || nights.value <= 0) return 0
  const price = property.value.basePrice || property.value.price || 0
  return nights.value * price
})

// 是否可以预订
const canBook = computed(() => {
  return bookingForm.checkInDate &&
    bookingForm.checkOutDate &&
    bookingForm.guestCount > 0 &&
    nights.value > 0
})

// 日期限制
const disabledStartDate = (time) => {
  return time.getTime() < Date.now() - 8.64e7
}

const disabledEndDate = (time) => {
  if (!bookingForm.checkInDate) return time.getTime() < Date.now() - 8.64e7
  return time.getTime() <= new Date(bookingForm.checkInDate).getTime()
}

// 加载房源详情
const loadPropertyDetail = async () => {
  loading.value = true
  try {
    const propertyId = route.params.id
    const res = await getPropertyDetail(propertyId)
    
    if (res.code === 200) {
      property.value = res.data
      
      // 解析图片JSON字符串
      if (property.value.images && typeof property.value.images === 'string') {
        try {
          property.value.images = JSON.parse(property.value.images)
        } catch (e) {
          property.value.images = []
        }
      }
      
      // 解析设施JSON字符串
      if (property.value.facilities && typeof property.value.facilities === 'string') {
        try {
          facilities.value = JSON.parse(property.value.facilities)
        } catch (e) {
          facilities.value = []
        }
      }
      
      checkFavorite() // 检查是否已收藏
      
      // 加载评论和评分数据
      await loadReviews()
      await loadRatingStatistics()
    } else {
      ElMessage.error(res.message || '加载房源详情失败')
    }
  } catch (error) {
    console.error('加载房源详情失败:', error)
    ElMessage.error('加载房源详情失败')
  } finally {
    loading.value = false
  }
}

// 加载评论列表
const loadReviews = async () => {
  if (!property.value?.id) return
  
  reviewsLoading.value = true
  try {
    const res = await getPropertyReviews(property.value.id, {
      page: reviewCurrentPage.value,
      pageSize: reviewPageSize.value
    })
    
    if (res.code === 200 && res.data) {
      // 后端返回的是IPage结构：{ records: [], total: 0, ... }
      const reviewData = res.data
      allReviews.value = reviewData.records || reviewData.list || []
      reviewTotal.value = reviewData.total || allReviews.value.length
      
      // 处理评论数据
      allReviews.value = allReviews.value.map(review => {
        // 计算星级评分（10分制转5星制）
        const rating = review.overallRating || review.rating || 0
        const ratingValue = typeof rating === 'number' ? rating : parseFloat(rating) || 0
        const numRating = typeof ratingValue === 'object' && ratingValue !== null 
          ? parseFloat(ratingValue.toString()) 
          : ratingValue
        return {
          ...review,
          starRating: numRating > 5 ? numRating / 2 : numRating
        }
      })
    }
  } catch (error) {
    console.error('加载评论失败:', error)
  } finally {
    reviewsLoading.value = false
  }
}

// 评论分页变化
const handleReviewPageChange = (page) => {
  reviewCurrentPage.value = page
  loadReviews()
}

// 加载评分统计
const loadRatingStatistics = async () => {
  if (!property.value?.id) return
  
  try {
    const res = await getPropertyRatingStatistics(property.value.id)
    
    if (res.code === 200 && res.data) {
      // 后端返回的字段名：overallScore, serviceScore, cleanlinessScore, facilitiesScore, locationScore
      overallScore.value = res.data.overallScore || 0
      serviceScore.value = res.data.serviceScore || 0
      cleanlinessScore.value = res.data.cleanlinessScore || 0
      facilitiesScore.value = res.data.facilitiesScore || 0
      locationScore.value = res.data.locationScore || 0
      
      // 计算星级评分（10分制转5星制）
      starRating.value = overallScore.value > 5 ? overallScore.value / 2 : overallScore.value
    }
  } catch (error) {
    console.error('加载评分统计失败:', error)
  }
}

// 解析图片JSON字符串
const parseImages = (images) => {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    return JSON.parse(images)
  } catch (e) {
    return []
  }
}

// 获取星级评分（10分制转5星制）
const getStarRating = (rating) => {
  if (!rating) return 0
  // 如果大于5，说明是10分制，需要除以2
  if (rating > 5) {
    return rating / 2
  }
  return rating
}

// 处理预订
const handleBooking = () => {
  if (!canBook.value) {
    ElMessage.warning('请完整填写预订信息')
    return
  }
  
  if (!isAvailable.value) {
    ElMessage.warning('所选日期房源不可用')
    return
  }

  router.push({
    path: '/booking',
    query: {
      propertyId: property.value.id,
      checkInDate: bookingForm.checkInDate,
      checkOutDate: bookingForm.checkOutDate,
      guestCount: bookingForm.guestCount
    }
  })
}

// 获取订单价格（使用日历价格）
const fetchPriceInfo = async () => {
  if (!property.value?.id || !bookingForm.checkInDate || !bookingForm.checkOutDate) {
    return
  }
  
  priceLoading.value = true
  try {
    const res = await calculatePrice({
      propertyId: property.value.id,
      checkInDate: bookingForm.checkInDate,
      checkOutDate: bookingForm.checkOutDate
    })
    
    if (res.code === 200 && res.data) {
      priceInfo.nights = res.data.nights || 0
      priceInfo.baseAmount = res.data.baseAmount || 0
      priceInfo.cleaningFee = res.data.cleaningFee || 0
      priceInfo.serviceFee = res.data.serviceFee || 0
      priceInfo.totalAmount = res.data.totalAmount || 0
    }
  } catch (error) {
    console.error('计算价格失败:', error)
  } finally {
    priceLoading.value = false
  }
}

// 检查房态可用性
const checkPropertyAvailability = async () => {
  if (!property.value?.id || !bookingForm.checkInDate || !bookingForm.checkOutDate) {
    isAvailable.value = true
    return
  }
  
  try {
    const res = await checkAvailability({
      propertyId: property.value.id,
      checkInDate: bookingForm.checkInDate,
      checkOutDate: bookingForm.checkOutDate
    })
    
    if (res.code === 200) {
      isAvailable.value = res.data === true
    }
  } catch (error) {
    console.error('检查房态失败:', error)
    isAvailable.value = true // 出错时默认可用
  }
}

// 监听日期变化，重新获取价格和房态
watch(
  () => [bookingForm.checkInDate, bookingForm.checkOutDate],
  async ([newCheckIn, newCheckOut]) => {
    if (newCheckIn && newCheckOut && property.value?.id) {
      await Promise.all([fetchPriceInfo(), checkPropertyAvailability()])
    }
  },
  { immediate: false }
)

// 获取适合人群
const getGuestType = (capacity) => {
  if (capacity <= 2) return '情侣/商务出行'
  if (capacity <= 4) return '家庭出游'
  if (capacity <= 6) return '家庭聚会'
  return '大型聚会'
}

// 格式化日期
const formatDate = (dateTime) => {
  if (!dateTime) return ''
  return new Date(dateTime).toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  })
}

// 显示评分详情
const showRatingDetail = (type) => {
  ElMessage.info(`点击了${type}评分，可以跳转到对应的详情页面`)
  // TODO: 实现跳转到评分详情页面
}

// 监听路由变化，如果是从评论页面返回，刷新评论
watch(() => route.query.refreshReviews, (newVal) => {
  if (newVal === 'true' && property.value?.id) {
    loadReviews()
    loadRatingStatistics()
    // 清除查询参数
    router.replace({ query: {} })
  }
})

onMounted(() => {
  loadPropertyDetail()
})
</script>

<style scoped>
/* 莫兰迪紫色变量 */
.morandi-theme {
  --m-purple-dark: #6D6A85;
  --m-purple-mid: #928DAB;
  --m-purple-light: #B8A9C9;
  --m-bg: #F4F3F7;
  --m-text: #4A4458;
  --m-text-light: #7A7589;
}

.property-detail-page {
  background-color: var(--m-bg);
  min-height: 100vh;
  padding-bottom: 80px;
}

/* 顶部透明导航 */
.glass-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 40px;
  background: rgba(244, 243, 247, 0.7);
  backdrop-filter: blur(15px);
  -webkit-backdrop-filter: blur(15px);
}

.back-btn {
  color: var(--m-purple-dark) !important;
  font-size: 15px;
  font-weight: 500;
}

.header-right-actions .el-button {
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(109, 106, 133, 0.2);
  color: var(--m-purple-mid);
}

.header-right-actions .el-button:hover,
.header-right-actions .el-button.is-favorite {
  background: var(--m-purple-light);
  color: #fff;
  border-color: var(--m-purple-light);
}

/* 详情容器 */
.detail-wrapper {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 40px;
}

/* 相册容器 */
.gallery-container {
  padding-top: 90px;
  position: relative;
}

.modern-carousel {
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(109, 106, 133, 0.15);
}

.carousel-img {
  width: 100%;
  height: 100%;
  display: block;
}

.image-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  background-color: #f5f7fa;
  color: var(--m-purple-mid);
}

.image-count-badge {
  position: absolute;
  bottom: 24px;
  right: 24px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  color: var(--m-purple-dark);
  padding: 10px 20px;
  border-radius: 30px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 500;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
}

/* 信息网格布局 */
.info-grid {
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 40px;
  margin-top: 40px;
}

/* 左侧主信息区 */
.info-main {
  background: #fff;
  border-radius: 24px;
  padding: 40px;
  box-shadow: 0 4px 20px rgba(109, 106, 133, 0.08);
}

/* 标题区域 */
.title-section {
  margin-bottom: 20px;
}

.main-title {
  font-size: 32px;
  color: var(--m-purple-dark);
  font-weight: 700;
  margin: 0 0 12px 0;
  line-height: 1.3;
}

.location-tag {
  color: var(--m-purple-mid);
  font-size: 15px;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 莫兰迪色系标签 */
.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}

.m-badge {
  background: rgba(146, 141, 171, 0.12);
  color: var(--m-purple-dark);
  padding: 8px 18px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
}

/* 详情块 */
.detail-block {
  margin: 10px 0;
}

.block-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin: 0 0 20px 0;
}

.description-content {
  font-size: 15px;
  line-height: 1.8;
  color: var(--m-text);
}

/* 设施图标网格 */
.facility-icons-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.f-icon-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: var(--m-purple-mid);
  font-size: 13px;
}

.f-icon-item .el-icon {
  font-size: 22px;
  background: #fff;
  padding: 16px;
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(109, 106, 133, 0.08);
  transition: all 0.3s ease;
}

.f-icon-item .el-icon.active {
  color: #fff;
  background: linear-gradient(135deg, var(--m-purple-mid) 0%, var(--m-purple-dark) 100%);
}

.no-facilities {
  grid-column: 1 / -1;
  text-align: center;
  color: var(--m-text-light);
  padding: 30px;
}

/* 房东卡片 */
.landlord-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  background: rgba(146, 141, 171, 0.06);
  border-radius: 16px;
}

.landlord-info {
  flex: 1;
}

.landlord-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin-bottom: 6px;
}

.landlord-phone {
  font-size: 14px;
  color: var(--m-text-light);
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 评分区域 - 莫兰迪风格 */
.rating-overview-morandi {
  display: flex;
  gap: 40px;
  align-items: flex-start;
}

.rating-main-score {
  text-align: center;
}

.score-circle {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--m-purple-light) 0%, var(--m-purple-mid) 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}

.score-circle .score-number {
  font-size: 32px;
  font-weight: 700;
  color: #fff;
  line-height: 1;
}

.score-circle .score-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.9);
  margin-top: 4px;
}

.rating-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 10px;
}

.rating-bar-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.bar-label {
  width: 70px;
  font-size: 14px;
  color: var(--m-text);
}

.rating-bar-item .el-progress {
  flex: 1;
}

.bar-score {
  width: 36px;
  text-align: right;
  font-weight: 600;
  color: var(--m-purple-dark);
}

/* 评论区 - 莫兰迪风格 */
.reviews-container-morandi {
  margin-top: 10px;
}

.review-list-morandi {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-item-morandi {
  padding: 20px;
  background: rgba(244, 243, 247, 0.6);
  border-radius: 16px;
  transition: all 0.3s ease;
}

.review-item-morandi:hover {
  background: rgba(244, 243, 247, 0.9);
  box-shadow: 0 4px 15px rgba(109, 106, 133, 0.1);
}

.review-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.review-user-info {
  flex: 1;
}

.review-user-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--m-purple-dark);
}

.review-date {
  font-size: 12px;
  color: var(--m-text-light);
  margin-top: 3px;
}

.review-content {
  font-size: 14px;
  line-height: 1.7;
  color: var(--m-text);
  margin-bottom: 12px;
}

.review-images {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.review-img {
  width: 90px;
  height: 90px;
  border-radius: 10px;
  cursor: pointer;
}

.review-reply-morandi {
  margin-top: 16px;
  padding: 16px 18px;
  background: linear-gradient(135deg, #ebe7f3 0%, #ddd8e8 100%);
  border-radius: 8px;
  border-left: 3px solid #a89bc2;
}

.reply-header {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.reply-label {
  font-size: 14px;
  font-weight: 600;
  color: #8b7fa8;
}

.reply-content {
  font-size: 14px;
  line-height: 1.8;
  color: #333;
  word-break: break-word;
}

.review-pagination {
  margin-top: 24px;
  display: flex;
  justify-content: center;
}

.no-reviews {
  padding: 40px 0;
}

/* 入住规则 */
.rules-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.rule-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  background: rgba(146, 141, 171, 0.06);
  border-radius: 14px;
}

.rule-item .el-icon {
  font-size: 24px;
  color: var(--m-purple-mid);
}

.rule-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rule-label {
  font-size: 12px;
  color: var(--m-text-light);
}

.rule-value {
  font-size: 15px;
  font-weight: 600;
  color: var(--m-purple-dark);
}

/* 右侧预订卡片 */
.booking-sidebar {
  position: relative;
}

.glass-booking-card {
  position: sticky;
  top: 100px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 24px;
  padding: 32px;
  box-shadow: 0 25px 50px rgba(109, 106, 133, 0.12);
}

.price-header {
  margin-bottom: 28px;
  color: var(--m-purple-dark);
  display: flex;
  align-items: baseline;
}

.price-header .currency {
  font-size: 22px;
  font-weight: 600;
}

.price-header .amount {
  font-size: 40px;
  font-weight: 700;
  font-family: 'Georgia', serif;
  margin: 0 4px;
}

.price-header .unit {
  font-size: 15px;
  color: var(--m-text-light);
}

/* 预订表单 */
.booking-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.date-picker-box {
  width: 100%;
}

.guest-selector {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.guest-label {
  font-size: 14px;
  color: var(--m-text);
  font-weight: 500;
}

/* 价格详情 */
.price-detail-box {
  padding: 20px;
  background: rgba(146, 141, 171, 0.06);
  border-radius: 14px;
}

.price-row {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  color: var(--m-text);
}

.price-row.total {
  font-size: 16px;
  font-weight: 600;
}

.price-row .total-price {
  color: var(--m-purple-dark);
  font-size: 20px;
}

.price-placeholder {
  text-align: center;
  color: var(--m-text-light);
  font-size: 14px;
}

.price-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--m-text-light);
}

.availability-alert {
  border-radius: 10px;
}

/* 渐变紫色按钮 */
.main-action-btn {
  width: 100%;
  height: 56px;
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
  border-radius: 16px !important;
  font-size: 16px !important;
  font-weight: 600 !important;
  letter-spacing: 1px;
  transition: all 0.3s ease;
}

.main-action-btn:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 12px 25px rgba(109, 106, 133, 0.35);
}

.main-action-btn:disabled {
  background: linear-gradient(135deg, #c4c1d0 0%, #a8a5b5 100%) !important;
  cursor: not-allowed;
}

.booking-hint {
  text-align: center;
  font-size: 12px;
  color: var(--m-text-light);
  margin: 16px 0 0 0;
}

/* Element Plus 样式覆盖 */
:deep(.el-divider) {
  margin: 28px 0;
  border-color: rgba(146, 141, 171, 0.15);
}

:deep(.el-rate__icon) {
  color: var(--m-purple-light) !important;
}

:deep(.el-rate__icon.is-active) {
  color: var(--m-purple-dark) !important;
}

:deep(.el-progress__inner) {
  border-radius: 10px;
}

:deep(.el-carousel__arrow) {
  background-color: rgba(255, 255, 255, 0.9);
  color: var(--m-purple-dark);
}

:deep(.el-carousel__arrow:hover) {
  background-color: var(--m-purple-light);
  color: #fff;
}

:deep(.el-input-number) {
  --el-color-primary: var(--m-purple-mid);
}

:deep(.el-pagination .el-pager li.is-active) {
  background-color: var(--m-purple-mid);
  color: #fff !important;
}

/* 响应式 */
@media (max-width: 1200px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
  
  .booking-sidebar {
    order: -1;
  }
  
  .glass-booking-card {
    position: relative;
    top: 0;
  }
}

@media (max-width: 768px) {
  .glass-header {
    padding: 12px 20px;
  }
  
  .detail-wrapper {
    padding: 0 16px;
  }
  
  .gallery-container {
    padding-top: 70px;
  }
  
  .modern-carousel {
    border-radius: 16px;
  }
  
  .info-main {
    padding: 24px;
    border-radius: 16px;
  }
  
  .main-title {
    font-size: 24px;
  }
  
  .facility-icons-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  
  .rules-grid {
    grid-template-columns: 1fr;
  }
  
  .rating-overview-morandi {
    flex-direction: column;
    align-items: center;
  }
  
  .glass-booking-card {
    padding: 24px;
    border-radius: 16px;
  }
}
</style>
