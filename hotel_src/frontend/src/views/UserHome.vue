<template>
  <div class="user-home">
    <!-- 顶部Hero区域 -->
    <div class="hero-section">
      <div class="hero-bg">
        <div class="hero-overlay"></div>
        <div class="hero-text">
          <h1 class="hero-title">寻找心仪的避世之所</h1>
          <p class="hero-subtitle">莫兰迪紫调 · 感受温润如玉的居住艺术</p>
        </div>
      </div>
      
      <!-- 悬浮毛玻璃搜索框 -->
      <div class="floating-search-wrap">
        <div class="glass-search-box">
          <el-form :inline="true" :model="searchForm" class="modern-form">
            <div class="input-group">
              <span class="input-label">目的地</span>
              <el-input 
                v-model="searchForm.city" 
                placeholder="想去哪里？" 
                :prefix-icon="Location"
                clearable
              />
            </div>
            
            <div class="v-divider"></div>
            
            <div class="input-group date-picker-group">
              <span class="input-label">行程时间</span>
              <div class="date-range">
                <el-date-picker
                  v-model="searchForm.checkInDate"
                  type="date"
                  placeholder="入住"
                  :disabled-date="disabledStartDate"
                  format="MM-DD"
                  value-format="YYYY-MM-DD"
                />
                <span class="date-sep">-</span>
                <el-date-picker
                  v-model="searchForm.checkOutDate"
                  type="date"
                  placeholder="退房"
                  :disabled-date="disabledEndDate"
                  format="MM-DD"
                  value-format="YYYY-MM-DD"
                />
              </div>
            </div>
            
            <div class="v-divider"></div>
            
            <div class="input-group guest-group">
              <span class="input-label">入住人数</span>
              <el-input-number
                v-model="searchForm.guestCount"
                :min="1"
                :max="10"
                controls-position="right"
              />
            </div>
            
            <div class="v-divider"></div>
            
            <!-- 价格筛选 -->
            <div class="input-group price-group">
              <span class="input-label">价格区间</span>
              <el-popover
                placement="bottom"
                :width="360"
                trigger="click"
                popper-class="price-filter-popover"
              >
                <template #reference>
                  <el-button class="price-btn">
                    <el-icon><Wallet /></el-icon>
                    <span>{{ priceRangeText || '不限' }}</span>
                  </el-button>
                </template>
                
                <div class="price-filter-content">
                  <div class="price-filter-header">
                    <span>价格范围</span>
                    <span class="price-range-display">￥{{ searchForm.minPrice || 0 }} - ￥{{ searchForm.maxPrice || '2,200' }}+</span>
                  </div>
                  
                  <div class="price-slider">
                    <el-slider
                      v-model="priceRange"
                      range
                      :min="0"
                      :max="2200"
                      :step="50"
                      @change="handlePriceSliderChange"
                    />
                  </div>
                  
                  <div class="price-tags">
                    <el-tag
                      v-for="tag in priceTags"
                      :key="tag.label"
                      :class="{ active: isPriceTagActive(tag) }"
                      @click="selectPriceTag(tag)"
                    >
                      {{ tag.label }}
                    </el-tag>
                  </div>
                  
                  <div class="price-filter-actions">
                    <el-button @click="clearPriceFilter">清除</el-button>
                    <el-button type="primary" @click="applyPriceFilter">应用</el-button>
                  </div>
                </div>
              </el-popover>
            </div>

            <div class="input-actions">
              <el-button type="primary" class="purple-search-btn" @click="handleSearch">
                <el-icon><Search /></el-icon> 探索房源
              </el-button>
              <el-button @click="handleReset" class="reset-btn">重置</el-button>
            </div>
          </el-form>
        </div>
      </div>
    </div>

    <!-- 沉浸式天气轮播 -->
    <div class="weather-section modern-weather-showcase" v-loading="weatherLoading">
      <transition name="fade-bg">
        <div 
          :key="activeWeather?.cityName" 
          class="weather-bg-layer"
          :style="{ backgroundImage: `linear-gradient(rgba(109, 106, 133, 0.4), rgba(109, 106, 133, 0.8)), url(${activeCityImage})` }"
        ></div>
      </transition>

      <div class="weather-content-inner">
        <div class="section-header">
          <div class="section-title">
            <span class="title-icon"><el-icon><Sunny /></el-icon></span>
            <h3>{{ seasonTag }} · 热门目的地</h3>
          </div>
          <div class="location-info" v-if="userLocation.city">
            <el-icon><LocationFilled /></el-icon>
            <span>当前位置：{{ userLocation.city }}</span>
            <el-button type="warning" size="small" @click="refreshLocation" :loading="locationLoading" class="refresh-btn">
              <el-icon><Refresh /></el-icon> 重新定位
            </el-button>
          </div>
          <div class="location-info" v-else>
            <el-button type="warning" size="small" @click="refreshLocation" :loading="locationLoading" class="refresh-btn">
              <el-icon><LocationFilled /></el-icon> 点击定位
            </el-button>
          </div>
        </div>

        <div class="active-weather-display" v-if="activeWeather">
          <transition name="slide-up" mode="out-in">
            <div :key="activeWeather.cityCode" class="weather-detail-wrap" @click="searchByCity(activeWeather.cityName)">
              <div class="weather-main">
                <span class="big-icon">{{ activeWeather.icon }}</span>
                <div class="city-info">
                  <h2 class="city-name-huge">{{ activeWeather.cityName }}</h2>
                  <p class="city-slogan">探索该城市的独特风情</p>
                </div>
              </div>
              
              <div class="weather-stats">
                <div class="stat-item">
                  <span class="label">天气</span>
                  <span class="value">{{ activeWeather.weather }}</span>
                </div>
                <div class="stat-item">
                  <span class="label">气温</span>
                  <span class="value">{{ activeWeather.tempLow }}° ~ {{ activeWeather.tempHigh }}°C</span>
                </div>
              </div>
            </div>
          </transition>
          
          <div class="carousel-indicators">
            <div 
              v-for="(w, index) in weatherList" 
              :key="w.cityCode" 
              class="indicator-dot"
              :class="{ active: activeIndex === index }"
              @click="activeIndex = index"
            ></div>
          </div>
        </div>
      </div>
    </div>

    <!-- 热门民宿推荐 -->
    <div class="hot-properties-section">
      <div class="section-header">
        <div class="section-title">
          <span class="title-icon fire"><el-icon><TrendCharts /></el-icon></span>
          <h3>热门民宿推荐</h3>
          <el-tag type="danger" effect="dark" size="small" class="hot-badge">HOT</el-tag>
        </div>
        <el-button link type="primary" @click="scrollToAllProperties" class="more-link">
          查看全部 <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
      <div class="hot-property-grid" v-loading="hotLoading">
        <el-card
          v-for="property in hotPropertyList"
          :key="property.id"
          class="property-card"
          shadow="hover"
          @click="viewProperty(property.id)"
        >
          <template #header>
            <div class="card-header">
              <el-image
                :src="parseImages(property.images)?.[0] || '/placeholder.jpg'"
                fit="cover"
                class="property-image"
              >
                <template #error>
                  <div class="image-slot">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <el-tag type="danger" size="small" class="hot-tag">热门</el-tag>
              <el-button
                :icon="isFavorite(property.id) ? StarFilled : Star"
                circle
                :type="isFavorite(property.id) ? 'warning' : 'default'"
                size="small"
                class="favorite-btn"
                @click.stop="toggleFavorite(property)"
              />
            </div>
          </template>
          
          <div class="property-info">
            <h3 class="property-name">{{ property.name }}</h3>
            <p class="property-location">
              <el-icon><Location /></el-icon>
              {{ property.city }} · {{ property.address }}
            </p>
            <div class="property-details">
              <el-tag size="small">{{ property.propertyType || '民宿' }}</el-tag>
              <span class="capacity">最多 {{ property.capacity }} 人</span>
            </div>
            <div class="property-footer">
              <div class="price">
                <span class="price-label">￥</span>
                <span class="price-value">{{ property.basePrice || 0 }}</span>
                <span class="price-unit">/晚</span>
              </div>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 所有房源列表 -->
    <div class="all-properties-section" ref="allPropertiesRef">
      <div class="section-header">
        <h3><el-icon><House /></el-icon> 所有房源</h3>
      </div>
      <div class="property-list" v-loading="loading">
        <el-empty v-if="!loading && propertyList.length === 0" description="暂无房源" />
        
        <div class="property-grid-wrapper">
          <div class="property-grid">
            <el-card
              v-for="property in propertyList"
              :key="property.id"
              class="property-card"
              shadow="hover"
              @click="viewProperty(property.id)"
            >
              <template #header>
                <div class="card-header">
                  <el-image
                    :src="parseImages(property.images)?.[0] || '/placeholder.jpg'"
                    fit="cover"
                    class="property-image"
                  >
                    <template #error>
                      <div class="image-slot">
                        <el-icon><Picture /></el-icon>
                      </div>
                    </template>
                  </el-image>
                  <el-tag
                    v-if="property.status === 1"
                    type="success"
                    size="small"
                    class="status-tag"
                  >
                    可预订
                  </el-tag>
                  <el-button
                    :icon="isFavorite(property.id) ? StarFilled : Star"
                    circle
                    :type="isFavorite(property.id) ? 'warning' : 'default'"
                    size="small"
                    class="favorite-btn"
                    @click.stop="toggleFavorite(property)"
                  />
                </div>
              </template>
              
              <div class="property-info">
                <h3 class="property-name">{{ property.name }}</h3>
                <p class="property-location">
                  <el-icon><Location /></el-icon>
                  {{ property.city }} · {{ property.address }}
                </p>
                <p class="property-description">{{ property.description }}</p>
                
                <div class="property-details">
                  <el-tag size="small">{{ property.propertyType || '民宿' }}</el-tag>
                  <span class="capacity">最多 {{ property.capacity || property.maxGuests }} 人</span>
                </div>
                
                <div class="property-footer">
                  <div class="price">
                    <span class="price-label">￥</span>
                    <span class="price-value">{{ property.basePrice || property.price || 0 }}</span>
                    <span class="price-unit">/晚</span>
                  </div>
                </div>
              </div>
            </el-card>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination" v-if="total > 0">
          <el-pagination
            :current-page="currentPage"
            :page-size="pageSize"
            :total="total"
            :page-sizes="[9, 18, 27, 36]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Location, Picture, Star, StarFilled, Wallet, Sunny, LocationFilled, TrendCharts, ArrowRight, House, Refresh } from '@element-plus/icons-vue'
import { getPropertyList, getHotProperties } from '@/api/property'
import { getHotCitiesWeather, getSeasonTag, getUserCity, getCityByCoords } from '@/api/weather'
import { useUserStore } from '@/stores/user'

// 导入本地城市图片
import beijingImg from '@/assets/cities/beijing.png'
import shanghaiImg from '@/assets/cities/shanghai.png'
import hangzhouImg from '@/assets/cities/hangzhou.png'
import sanyaImg from '@/assets/cities/sanya.png'
import chengduImg from '@/assets/cities/chengdu.png'
import xiamenImg from '@/assets/cities/xiamen.png'
import xianImg from '@/assets/cities/xian.png'
import chongqingImg from '@/assets/cities/chongqing.png'
import morenImg from '@/assets/cities/moren.png'

const router = useRouter()
const userStore = useUserStore()

// 引用元素
const allPropertiesRef = ref(null)

// 用户位置
const userLocation = reactive({
  city: '',
  lat: null,
  lng: null
})

// 天气数据
const weatherLoading = ref(false)
const weatherList = ref([])
const seasonTag = ref(getSeasonTag())

// 轮播相关
const activeIndex = ref(0)
const timer = ref(null)

// 城市风景图库（使用本地图片）
const cityImages = {
  '北京': beijingImg,
  '上海': shanghaiImg,
  '杭州': hangzhouImg,
  '三亚': sanyaImg,
  '成都': chengduImg,
  '厦门': xiamenImg,
  '西安': xianImg,
  '重庆': chongqingImg,
  '默认': morenImg
}

// 计算当前展示的天气对象
const activeWeather = computed(() => {
  return weatherList.value[activeIndex.value] || null
})

// 计算当前城市背景图
const activeCityImage = computed(() => {
  if (!activeWeather.value) return cityImages['默认']
  return cityImages[activeWeather.value.cityName] || cityImages['默认']
})

// 启动轮播逻辑
const startCarousel = () => {
  stopCarousel()
  timer.value = setInterval(() => {
    if (weatherList.value.length > 0) {
      activeIndex.value = (activeIndex.value + 1) % weatherList.value.length
    }
  }, 5000)
}

const stopCarousel = () => {
  if (timer.value) {
    clearInterval(timer.value)
    timer.value = null
  }
}

// 定位状态
const locationLoading = ref(false)

// 热门民宿
const hotLoading = ref(false)
const hotPropertyList = ref([])

// 获取用户当前位置
const getUserLocation = async () => {
  // 先检查本地存储是否有缓存的位置信息
  const cachedLocation = localStorage.getItem('userLocation')
  if (cachedLocation) {
    try {
      const cached = JSON.parse(cachedLocation)
      // 检查缓存是否过期（24小时）
      if (cached.timestamp && Date.now() - cached.timestamp < 24 * 60 * 60 * 1000) {
        userLocation.city = cached.city
        userLocation.lat = cached.lat
        userLocation.lng = cached.lng
        if (cached.city && cached.city !== '未知') {
          searchForm.city = cached.city
        }
        console.log('使用缓存位置:', cached.city)
        loadHotProperties()
        return
      }
    } catch (e) {
      console.error('解析缓存位置失败:', e)
    }
  }

  // 优先使用浏览器GPS定位（更精准）
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      async (position) => {
        const lat = position.coords.latitude
        const lng = position.coords.longitude
        userLocation.lat = lat
        userLocation.lng = lng
        
        // 通过经纬度获取城市名称
        try {
          const cityData = await getCityByCoords(lat, lng)
          userLocation.city = cityData.city
          if (cityData.city && cityData.city !== '未知') {
            searchForm.city = cityData.city
          }
        } catch (e) {
          userLocation.city = '未知'
        }
        
        // 保存到本地存储
        saveLocationToCache()
        console.log('GPS定位成功:', userLocation.city)
        loadHotProperties()
      },
      async (error) => {
        console.log('GPS定位失败，使用IP定位:', error.message)
        await fallbackToIPLocation()
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
    )
  } else {
    await fallbackToIPLocation()
  }
}

// IP定位备用方案
const fallbackToIPLocation = async () => {
  try {
    const locationData = await getUserCity()
    userLocation.city = locationData.city
    userLocation.lat = locationData.lat
    userLocation.lng = locationData.lng
    
    if (locationData.city && locationData.city !== '未知') {
      searchForm.city = locationData.city
    }
    
    // 保存到本地存储
    saveLocationToCache()
    console.log('IP定位成功:', locationData.city)
  } catch (error) {
    console.error('获取位置失败:', error)
    userLocation.city = ''
  }
  loadHotProperties()
}

// 保存位置到本地存储
const saveLocationToCache = () => {
  const locationCache = {
    city: userLocation.city,
    lat: userLocation.lat,
    lng: userLocation.lng,
    timestamp: Date.now()
  }
  localStorage.setItem('userLocation', JSON.stringify(locationCache))
}

// 刷新定位（清除缓存后重新定位）
const refreshLocation = async () => {
  // 清除缓存
  localStorage.removeItem('userLocation')
  locationLoading.value = true
  
  // 优先使用浏览器GPS定位
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      async (position) => {
        const lat = position.coords.latitude
        const lng = position.coords.longitude
        userLocation.lat = lat
        userLocation.lng = lng
        
        try {
          const cityData = await getCityByCoords(lat, lng)
          userLocation.city = cityData.city
          if (cityData.city && cityData.city !== '未知') {
            searchForm.city = cityData.city
          }
          ElMessage.success(`定位成功：${cityData.city}`)
        } catch (e) {
          userLocation.city = '未知'
          ElMessage.warning('获取城市名称失败')
        }
        
        saveLocationToCache()
        locationLoading.value = false
        loadHotProperties()
      },
      async (error) => {
        console.log('GPS定位失败，使用IP定位:', error.message)
        try {
          const locationData = await getUserCity()
          userLocation.city = locationData.city
          userLocation.lat = locationData.lat
          userLocation.lng = locationData.lng
          
          if (locationData.city && locationData.city !== '未知') {
            searchForm.city = locationData.city
            ElMessage.success(`定位成功：${locationData.city}`)
          } else {
            ElMessage.warning('定位失败，请检查网络连接')
          }
          
          saveLocationToCache()
        } catch (e) {
          ElMessage.error('定位失败')
          userLocation.city = ''
        }
        locationLoading.value = false
        loadHotProperties()
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
    )
  } else {
    try {
      const locationData = await getUserCity()
      userLocation.city = locationData.city
      userLocation.lat = locationData.lat
      userLocation.lng = locationData.lng
      
      if (locationData.city && locationData.city !== '未知') {
        searchForm.city = locationData.city
        ElMessage.success(`定位成功：${locationData.city}`)
      }
      
      saveLocationToCache()
    } catch (e) {
      ElMessage.error('定位失败')
    }
    locationLoading.value = false
    loadHotProperties()
  }
}

// 加载天气数据
const loadWeatherData = async () => {
  weatherLoading.value = true
  try {
    weatherList.value = await getHotCitiesWeather()
    startCarousel()
  } catch (error) {
    console.error('加载天气失败:', error)
  } finally {
    weatherLoading.value = false
  }
}

// 加载热门民宿
const loadHotProperties = async () => {
  hotLoading.value = true
  try {
    const res = await getHotProperties({ limit: 6, city: userLocation.city || undefined })
    if (res.code === 200) {
      // 解析房源图片JSON字符串
      const properties = res.data || []
      hotPropertyList.value = properties.map(property => {
        if (property.images && typeof property.images === 'string') {
          try {
            property.images = JSON.parse(property.images)
          } catch (e) {
            property.images = []
          }
        }
        return property
      })
    }
  } catch (error) {
    console.error('加载热门民宿失败:', error)
  } finally {
    hotLoading.value = false
  }
}

// 解析图片数据
const parseImages = (images) => {
  if (!images) return []
  if (typeof images === 'string') {
    try {
      return JSON.parse(images)
    } catch (e) {
      return []
    }
  }
  return images
}

// 按城市搜索
const searchByCity = (cityName) => {
  searchForm.city = cityName
  handleSearch()
}

// 滚动到所有房源
const scrollToAllProperties = () => {
  if (allPropertiesRef.value) {
    allPropertiesRef.value.scrollIntoView({ behavior: 'smooth' })
  }
}

// 获取当前用户的收藏存储key
const getFavoritesKey = () => {
  const userId = userStore.userInfo.id
  return `userFavorites_${userId}`
}

// 搜索表单
const searchForm = reactive({
  city: '',
  checkInDate: '',
  checkOutDate: '',
  guestCount: 2,
  minPrice: null,
  maxPrice: null
})

// 价格筛选相关
const priceRange = ref([0, 2200])
const priceTags = [
  { label: '￥0 - ￥200', min: 0, max: 200 },
  { label: '￥200 - ￥350', min: 200, max: 350 },
  { label: '￥350 - ￥450', min: 350, max: 450 },
  { label: '￥450 - ￥550', min: 450, max: 550 },
  { label: '￥550 - ￥1,000', min: 550, max: 1000 },
  { label: '￥1,000 - ￥1,600', min: 1000, max: 1600 },
  { label: '￥1,600 - ￥2,200', min: 1600, max: 2200 },
  { label: '> ￥2,200', min: 2200, max: null }
]

// 价格范围文本
const priceRangeText = computed(() => {
  if (searchForm.minPrice === null && searchForm.maxPrice === null) {
    return ''
  }
  if (searchForm.maxPrice === null) {
    return `(￥${searchForm.minPrice}+)`
  }
  return `(￥${searchForm.minPrice}-￥${searchForm.maxPrice})`
})

// 判断价格标签是否激活
const isPriceTagActive = (tag) => {
  return searchForm.minPrice === tag.min && searchForm.maxPrice === tag.max
}

// 选择价格标签
const selectPriceTag = (tag) => {
  searchForm.minPrice = tag.min
  searchForm.maxPrice = tag.max
  priceRange.value = [tag.min, tag.max || 2200]
}

// 价格滑条变化
const handlePriceSliderChange = (value) => {
  searchForm.minPrice = value[0]
  searchForm.maxPrice = value[1] >= 2200 ? null : value[1]
}

// 清除价格筛选
const clearPriceFilter = () => {
  searchForm.minPrice = null
  searchForm.maxPrice = null
  priceRange.value = [0, 2200]
}

// 应用价格筛选
const applyPriceFilter = () => {
  handleSearch()
}

// 列表数据
const loading = ref(false)
const propertyList = ref([])
const currentPage = ref(1)
const pageSize = ref(9)
const total = ref(0)
const favorites = ref([])

// 加载收藏列表
const loadFavorites = () => {
  const favoritesKey = getFavoritesKey()
  const saved = localStorage.getItem(favoritesKey)
  if (saved) {
    try {
      favorites.value = JSON.parse(saved)
    } catch (e) {
      favorites.value = []
    }
  }
}

// 保存收藏列表
const saveFavorites = () => {
  const favoritesKey = getFavoritesKey()
  localStorage.setItem(favoritesKey, JSON.stringify(favorites.value))
}

// 判断是否已收藏
const isFavorite = (propertyId) => {
  return favorites.value.some(fav => fav.id === propertyId)
}

// 切换收藏状态
const toggleFavorite = (property) => {
  const index = favorites.value.findIndex(fav => fav.id === property.id)
  
  if (index > -1) {
    // 已收藏，移除收藏
    favorites.value.splice(index, 1)
    ElMessage.success('已取消收藏')
  } else {
    // 未收藏，添加收藏
    favorites.value.push(property)
    ElMessage.success('收藏成功')
  }
  
  saveFavorites()
}

// 日期限制
const disabledStartDate = (time) => {
  return time.getTime() < Date.now() - 8.64e7
}

const disabledEndDate = (time) => {
  if (!searchForm.checkInDate) return time.getTime() < Date.now() - 8.64e7
  return time.getTime() < new Date(searchForm.checkInDate).getTime()
}

// 搜索房源
const handleSearch = () => {
  currentPage.value = 1
  loadPropertyList()
}

// 重置搜索
const handleReset = () => {
  searchForm.city = ''
  searchForm.checkInDate = ''
  searchForm.checkOutDate = ''
  searchForm.guestCount = 2
  searchForm.minPrice = null
  searchForm.maxPrice = null
  priceRange.value = [0, 2200]
  loadPropertyList()
}

// 加载房源列表
const loadPropertyList = async () => {
  loading.value = true
  try {
    const res = await getPropertyList({
      page: currentPage.value,
      pageSize: pageSize.value,
      city: searchForm.city || undefined,
      minCapacity: searchForm.guestCount || undefined,
      minPrice: searchForm.minPrice || undefined,
      maxPrice: searchForm.maxPrice || undefined,
      status: 1
    })
    
    if (res.code === 200) {
      // 解析房源图片JSON字符串
      const properties = res.data.records || []
      propertyList.value = properties.map(property => {
        // 如果images是字符串，解析为JavaScript数组
        if (property.images && typeof property.images === 'string') {
          try {
            property.images = JSON.parse(property.images)
          } catch (e) {
            property.images = []
          }
        }
        return property
      })
      total.value = res.data.total || 0
      console.log('加载房源数量:', propertyList.value.length, '总数:', total.value)
    } else {
      ElMessage.error(res.message || '加载房源失败')
    }
  } catch (error) {
    console.error('加载房源列表失败:', error)
    ElMessage.error('加载房源失败')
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
  // 携带搜索信息跳转到预订页面
  const query = {
    propertyId,
    checkInDate: searchForm.checkInDate,
    checkOutDate: searchForm.checkOutDate,
    guestCount: searchForm.guestCount
  }
  router.push({ path: '/booking', query })
}

// 分页处理
const handleSizeChange = (val) => {
  pageSize.value = val
  currentPage.value = 1
  loadPropertyList()
}

const handleCurrentChange = (val) => {
  currentPage.value = val
  loadPropertyList()
}

// 初始化
onMounted(() => {
  loadFavorites()
  loadPropertyList()
  loadWeatherData()
  getUserLocation()
})

// 组件卸载时清除定时器
onUnmounted(() => {
  stopCarousel()
})
</script>

<style scoped>
/* 定义莫兰迪紫色变量 */
:root {
  --morandi-purple-dark: #6D6A85;
  --morandi-purple-light: #928DAB;
  --bg-gray: #F8F9FA;
}

/* 主容器 */
.user-home {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px 40px;
  min-height: 100vh;
  background-color: #F8F9FA;
}

/* ===================== Hero区域 ===================== */
.hero-section {
  position: relative;
  height: 450px;
  margin: -20px -20px 120px;
}

.hero-bg {
  height: 100%;
  background-image: url('../assets/hero-bg.png');
  background-size: cover;
  background-position: center;
  border-radius: 0 0 50px 50px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  position: relative;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(109, 106, 133, 0.5) 0%, rgba(0,0,0,0.3) 100%);
  border-radius: 0 0 50px 50px;
}

.hero-text {
  position: relative;
  z-index: 1;
  text-align: center;
  color: white;
}

.hero-title {
  font-size: 48px;
  font-weight: 300;
  letter-spacing: 6px;
  text-shadow: 0 4px 15px rgba(0,0,0,0.2);
  margin-bottom: 15px;
}

.hero-subtitle {
  font-size: 18px;
  letter-spacing: 3px;
  font-weight: 200;
  opacity: 0.9;
}

/* ===================== 悬浮毛玻璃搜索框 ===================== */
.floating-search-wrap {
  position: absolute;
  bottom: -60px;
  left: 50%;
  transform: translateX(-50%);
  width: 95%;
  max-width: 1200px;
  z-index: 10;
}

.glass-search-box {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  padding: 30px 35px;
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 25px 50px rgba(109, 106, 133, 0.2);
}

.modern-form {
  display: flex;
  align-items: flex-end;
  gap: 0;
  flex-wrap: nowrap;
}

.input-group {
  flex: 1;
  min-width: 120px;
}

.input-group.date-picker-group {
  flex: 1.5;
  min-width: 200px;
}

.input-group.guest-group {
  flex: 0 0 110px;
}

.input-group.price-group {
  flex: 0 0 130px;
}

.input-label {
  display: block;
  font-size: 13px;
  color: #6D6A85;
  font-weight: 600;
  margin-bottom: 10px;
  letter-spacing: 0.5px;
}

.v-divider {
  width: 1px;
  height: 45px;
  background: rgba(109, 106, 133, 0.15);
  margin: 0 25px;
  flex-shrink: 0;
  align-self: flex-end;
  margin-bottom: 8px;
}

.date-range {
  display: flex;
  align-items: center;
  gap: 8px;
}

.date-sep {
  color: #928DAB;
  font-weight: 500;
}

.input-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
  margin-left: 20px;
}

/* 输入框样式 */
.input-group :deep(.el-input__wrapper),
.input-group :deep(.el-input-number) {
  border-radius: 12px;
  border: 2px solid #e8e6f0;
  box-shadow: none;
  transition: all 0.3s;
}

.input-group :deep(.el-input__wrapper):hover,
.input-group :deep(.el-input__wrapper.is-focus) {
  border-color: #928DAB;
  box-shadow: 0 0 0 3px rgba(146, 141, 171, 0.15);
}

.price-btn {
  width: 100%;
  border-radius: 12px;
  border: 2px solid #e8e6f0;
  height: 40px;
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: center;
  color: #6D6A85;
}

.price-btn:hover {
  border-color: #928DAB;
  color: #6D6A85;
}

/* 搜索按钮 */
.purple-search-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  border: none !important;
  height: 50px;
  padding: 0 30px !important;
  border-radius: 14px !important;
  font-weight: 500;
  font-size: 15px;
  transition: all 0.3s;
  letter-spacing: 1px;
}

.purple-search-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 25px rgba(109, 106, 133, 0.35);
}

.reset-btn {
  height: 50px;
  padding: 0 20px;
  border-radius: 14px;
  border: 2px solid #e8e6f0;
  color: #6D6A85;
}

.reset-btn:hover {
  border-color: #928DAB;
}

/* ===================== 通用区域标题 ===================== */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.section-title h3 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
  color: #6D6A85;
  position: relative;
  padding-left: 15px;
}

.section-title h3::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 22px;
  background: #928DAB;
  border-radius: 2px;
}

.title-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 22px;
}

.title-icon.fire {
  background: linear-gradient(135deg, #e8a4b8 0%, #c98ca7 100%);
}

.hot-badge {
  margin-left: 10px;
  background: linear-gradient(135deg, #e8a4b8 0%, #c98ca7 100%) !important;
  border: none !important;
}

.more-link {
  font-size: 14px;
  font-weight: 500;
  color: #928DAB !important;
}

.more-link:hover {
  color: #6D6A85 !important;
}

/* ===================== 沉浸式天气轮播 ===================== */
.modern-weather-showcase {
  height: 320px;
  position: relative;
  overflow: hidden;
  padding: 0 !important;
  background: #000;
  margin-bottom: 35px;
  border-radius: 24px;
  box-shadow: 0 15px 35px rgba(109, 106, 133, 0.25);
}

.weather-bg-layer {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  transition: transform 8s linear;
  z-index: 1;
}

.modern-weather-showcase:hover .weather-bg-layer {
  transform: scale(1.1);
}

.weather-content-inner {
  position: relative;
  z-index: 2;
  height: 100%;
  padding: 24px 28px 50px;
  display: flex;
  flex-direction: column;
  color: white;
}

.weather-content-inner .section-header {
  margin-bottom: 15px;
  flex-shrink: 0;
}

.weather-content-inner .section-title h3 {
  color: white;
}

.weather-content-inner .section-title h3::before {
  background: rgba(255, 255, 255, 0.5);
}

.weather-content-inner .title-icon {
  background: rgba(255, 255, 255, 0.2);
}

.weather-content-inner .location-info {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
}

.weather-content-inner .refresh-btn {
  margin-left: 10px;
  background: rgba(255, 255, 255, 0.95);
  border-color: transparent;
  color: #6D6A85;
  font-weight: 500;
  border-radius: 10px;
}

.weather-content-inner .refresh-btn:hover {
  background: #ffffff;
  color: #928DAB;
}

.active-weather-display {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: flex-start;
  padding-left: 20px;
  padding-bottom: 10px;
}

.weather-detail-wrap {
  text-align: left;
  cursor: pointer;
  transition: all 0.3s;
}

.weather-detail-wrap:hover {
  transform: scale(1.02);
}

.weather-main {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 20px;
  margin-bottom: 15px;
}

.big-icon {
  font-size: 65px;
  filter: drop-shadow(0 0 10px rgba(255, 255, 255, 0.5));
}

.city-info {
  text-align: left;
}

.city-name-huge {
  font-size: 36px;
  margin: 0;
  letter-spacing: 4px;
  font-weight: 700;
  color: white;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.3);
}

.city-slogan {
  font-size: 14px;
  opacity: 0.8;
  margin-top: 5px;
  color: white;
}

.weather-stats {
  display: flex;
  gap: 40px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  padding: 12px 30px;
  border-radius: 50px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.stat-item {
  display: flex;
  flex-direction: column;
}

.stat-item .label {
  font-size: 12px;
  opacity: 0.7;
  margin-bottom: 4px;
  color: white;
}

.stat-item .value {
  font-size: 16px;
  font-weight: 600;
  color: white;
}

.carousel-indicators {
  position: absolute;
  bottom: 15px;
  left: 48px;
  display: flex;
  gap: 10px;
  z-index: 10;
}

.indicator-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.3);
  transition: all 0.3s;
  cursor: pointer;
}

.indicator-dot:hover {
  background: rgba(255, 255, 255, 0.6);
}

.indicator-dot.active {
  width: 24px;
  border-radius: 4px;
  background: white;
}

/* 轮播过渡动画 */
.fade-bg-enter-active,
.fade-bg-leave-active {
  transition: opacity 1.5s ease;
}

.fade-bg-enter-from,
.fade-bg-leave-to {
  opacity: 0;
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.6s ease;
}

.slide-up-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.slide-up-leave-to {
  opacity: 0;
  transform: translateY(-20px);
}

@media (max-width: 800px) {
  .modern-weather-showcase {
    height: 350px;
  }
  
  .city-name-huge {
    font-size: 28px;
  }
  
  .big-icon {
    font-size: 50px;
  }
  
  .weather-stats {
    padding: 10px 20px;
    gap: 20px;
  }
}

/* ===================== 热门民宿区域 ===================== */
.hot-properties-section {
  margin-bottom: 35px;
  padding: 28px;
  background: white;
  border-radius: 24px;
  box-shadow: 0 8px 30px rgba(109, 106, 133, 0.08);
}

.hot-property-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 28px;
}

@media (max-width: 1200px) {
  .hot-property-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 800px) {
  .hot-property-grid { grid-template-columns: repeat(1, 1fr); }
}

/* ===================== 所有房源区域 ===================== */
.all-properties-section {
  margin-bottom: 35px;
  padding: 28px;
  background: white;
  border-radius: 24px;
  box-shadow: 0 8px 30px rgba(109, 106, 133, 0.08);
}

.all-properties-section .section-header h3 {
  color: #6D6A85;
}

.property-list { position: relative; }
.property-grid-wrapper { padding: 0; }

.property-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 28px;
}

@media (max-width: 1400px) {
  .property-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 900px) {
  .property-grid { grid-template-columns: repeat(1, 1fr); }
}

/* ===================== 房源卡片 ===================== */
.property-card {
  cursor: pointer;
  border-radius: 20px;
  overflow: hidden;
  border: none;
  transition: all 0.4s cubic-bezier(0.165, 0.84, 0.44, 1);
  box-shadow: 0 4px 15px rgba(109, 106, 133, 0.1);
}

.property-card:hover {
  transform: translateY(-10px);
  box-shadow: 0 25px 50px rgba(109, 106, 133, 0.2);
}

.property-card :deep(.el-card__header) {
  padding: 0;
  border: none;
}

.property-card :deep(.el-card__body) {
  padding: 18px 22px;
}

.card-header {
  position: relative;
  margin: 0;
  overflow: hidden;
}

.property-image {
  width: 100%;
  height: 210px;
  transition: transform 0.6s cubic-bezier(0.165, 0.84, 0.44, 1);
}

.property-card:hover .property-image {
  transform: scale(1.08);
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f5f3f7 0%, #e8e6f0 100%);
  color: #928DAB;
  font-size: 48px;
}

.status-tag, .hot-tag {
  position: absolute;
  top: 14px;
  right: 14px;
  border-radius: 8px;
  font-weight: 500;
}

.hot-tag {
  background: linear-gradient(135deg, #e8a4b8 0%, #c98ca7 100%) !important;
  border: none !important;
}

.favorite-btn {
  position: absolute;
  top: 14px;
  left: 14px;
  background: rgba(255, 255, 255, 0.95);
  border: none;
  box-shadow: 0 3px 10px rgba(0,0,0,0.12);
  transition: all 0.3s;
}

.favorite-btn:hover {
  transform: scale(1.15);
  background: white;
}

/* 房源信息 */
.property-info { padding: 0; }

.property-name {
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 12px 0;
  color: #4a4a5e;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.3s;
}

.property-card:hover .property-name {
  color: #6D6A85;
}

.property-location {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #928DAB;
  font-size: 13px;
  margin-bottom: 12px;
}

.property-description {
  color: #a5a5b8;
  font-size: 13px;
  line-height: 1.6;
  margin-bottom: 14px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.property-details {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.property-details .el-tag {
  border-radius: 8px;
  background: linear-gradient(135deg, #f5f3f7 0%, #e8e6f0 100%);
  border: none;
  color: #6D6A85;
}

.capacity {
  font-size: 13px;
  color: #928DAB;
}

.property-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 14px;
  border-top: 1px solid #f0eef5;
}

.price {
  display: flex;
  align-items: baseline;
}

.price-label {
  font-size: 15px;
  color: #6D6A85;
  font-weight: 500;
}

.price-value {
  font-size: 28px;
  color: #6D6A85;
  font-weight: 700;
  margin: 0 3px;
  font-family: 'Georgia', serif;
}

.price-unit {
  font-size: 13px;
  color: #928DAB;
}

/* ===================== 分页 ===================== */
.pagination {
  display: flex;
  justify-content: center;
  padding: 24px 0;
  margin-top: 10px;
}

.pagination :deep(.el-pagination) {
  --el-pagination-button-color: #6D6A85;
  --el-pagination-hover-color: #928DAB;
}

/* ===================== 价格筛选弹窗 ===================== */
.price-filter-content {
  padding: 18px 8px;
}

.price-filter-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
  color: #4a4a5e;
  margin-bottom: 22px;
}

.price-range-display {
  color: #6D6A85;
  font-weight: 500;
}

.price-slider {
  padding: 0 12px;
  margin-bottom: 22px;
}

.price-slider :deep(.el-slider__bar) {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%);
}

.price-slider :deep(.el-slider__button) {
  border-color: #6D6A85;
}

.price-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 22px;
}

.price-tags .el-tag {
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid #e8e6f0;
  background-color: #fff;
  color: #6D6A85;
  border-radius: 10px;
  padding: 8px 14px;
}

.price-tags .el-tag:hover {
  border-color: #928DAB;
  color: #6D6A85;
  background: #f9f8fb;
}

.price-tags .el-tag.active {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%);
  border-color: transparent;
  color: white;
}

.price-filter-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 18px;
  border-top: 1px solid #f0eef5;
}

.price-filter-actions .el-button--primary {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%);
  border: none;
}

/* ===================== 响应式调整 ===================== */
@media (max-width: 1100px) {
  .v-divider { display: none; }
  .modern-form { 
    flex-wrap: wrap; 
    gap: 20px;
  }
  .input-group { min-width: 180px; }
  .hero-title { font-size: 36px; }
}

@media (max-width: 768px) {
  .hero-section { height: 380px; margin-bottom: 100px; }
  .glass-search-box { padding: 22px; }
  .hero-title { font-size: 28px; letter-spacing: 3px; }
  .hero-subtitle { font-size: 14px; }
  .input-actions { width: 100%; justify-content: center; margin-left: 0; margin-top: 10px; }
}
</style>