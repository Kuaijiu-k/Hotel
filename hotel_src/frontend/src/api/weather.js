/**
 * 天气API服务
 * 使用免费的天气API获取热门城市天气
 */

import request from '@/utils/request'

// 热门旅游城市列表（包含城市代码）
export const hotCities = [
  { name: '北京', code: '101010100', province: '北京' },
  { name: '上海', code: '101020100', province: '上海' },
  { name: '杭州', code: '101210101', province: '浙江' },
  { name: '三亚', code: '101310201', province: '海南' },
  { name: '成都', code: '101270101', province: '四川' },
  { name: '厦门', code: '101230201', province: '福建' },
  { name: '西安', code: '101110101', province: '陕西' },
  { name: '重庆', code: '101040100', province: '重庆' }
]

// 天气图标映射
export const weatherIcons = {
  '晴': '☀️',
  '多云': '⛅',
  '阴': '☁️',
  '小雨': '🌧️',
  '中雨': '🌧️',
  '大雨': '🌧️',
  '暴雨': '⛈️',
  '雷阵雨': '⛈️',
  '小雪': '🌨️',
  '中雪': '🌨️',
  '大雪': '❄️',
  '雾': '🌫️',
  '霾': '🌫️',
  '阵雨': '🌦️',
  '阵雪': '🌨️'
}

// 获取天气图标
export const getWeatherIcon = (weather) => {
  for (const key in weatherIcons) {
    if (weather && weather.includes(key)) {
      return weatherIcons[key]
    }
  }
  return '🌤️'
}

// 获取季节推荐标签
export const getSeasonTag = () => {
  const month = new Date().getMonth() + 1
  if (month >= 3 && month <= 5) return '春季出游'
  if (month >= 6 && month <= 8) return '夏日避暑'
  if (month >= 9 && month <= 11) return '秋季赏景'
  return '冬季暖阳'
}

/**
 * 使用和风天气API获取天气信息
 * 免费API: https://devapi.qweather.com
 * 备用方案：模拟数据
 */
export const getWeatherData = async (cityCode) => {
  try {
    // 由于需要API Key，这里使用模拟数据
    // 实际项目中可以替换为真实API调用
    return generateMockWeather(cityCode)
  } catch (error) {
    console.error('获取天气失败:', error)
    return generateMockWeather(cityCode)
  }
}

// 生成模拟天气数据（实际项目应替换为真实API）
const generateMockWeather = (cityCode) => {
  const city = hotCities.find(c => c.code === cityCode)
  const weathers = ['晴', '多云', '阴', '小雨', '阵雨']
  const randomWeather = weathers[Math.floor(Math.random() * weathers.length)]
  
  // 根据季节和城市位置生成合理温度
  const month = new Date().getMonth() + 1
  let baseTemp = 15
  
  // 根据月份调整基础温度
  if (month >= 6 && month <= 8) baseTemp = 28
  else if (month >= 12 || month <= 2) baseTemp = 5
  else if (month >= 3 && month <= 5) baseTemp = 18
  else baseTemp = 20
  
  // 根据城市调整（南方城市温度较高）
  const southCities = ['三亚', '厦门', '杭州', '上海', '成都', '重庆']
  if (city && southCities.includes(city.name)) {
    baseTemp += 5
  }
  if (city && city.name === '三亚') {
    baseTemp += 8 // 三亚更热
  }
  
  const tempVariation = Math.floor(Math.random() * 6) - 3
  const temp = baseTemp + tempVariation
  const tempHigh = temp + Math.floor(Math.random() * 5) + 3
  const tempLow = temp - Math.floor(Math.random() * 5) - 2
  
  return {
    cityCode,
    cityName: city?.name || '未知',
    province: city?.province || '',
    weather: randomWeather,
    temp: temp,
    tempHigh: tempHigh,
    tempLow: tempLow,
    humidity: Math.floor(Math.random() * 40) + 40,
    windDir: ['东风', '西风', '南风', '北风', '东南风'][Math.floor(Math.random() * 5)],
    windScale: Math.floor(Math.random() * 3) + 1,
    icon: getWeatherIcon(randomWeather)
  }
}

// 批量获取热门城市天气
export const getHotCitiesWeather = async () => {
  const weatherPromises = hotCities.map(city => getWeatherData(city.code))
  const results = await Promise.all(weatherPromises)
  return results
}

// 城市名称英文转中文映射
const cityNameMap = {
  'beijing': '北京',
  'shanghai': '上海',
  'guangzhou': '广州',
  'shenzhen': '深圳',
  'hangzhou': '杭州',
  'nanjing': '南京',
  'suzhou': '苏州',
  'chengdu': '成都',
  'chongqing': '重庆',
  'wuhan': '武汉',
  'xian': '西安',
  "xi'an": '西安',
  'tianjin': '天津',
  'qingdao': '青岛',
  'dalian': '大连',
  'xiamen': '厦门',
  'sanya': '三亚',
  'haikou': '海口',
  'kunming': '昆明',
  'lijiang': '丽江',
  'guilin': '桂林',
  'zhengzhou': '郑州',
  'changsha': '长沙',
  'hefei': '合肥',
  'fuzhou': '福州',
  'nanchang': '南昌',
  'jinan': '济南',
  'shijiazhuang': '石家庄',
  'taiyuan': '太原',
  'shenyang': '沈阳',
  'harbin': '哈尔滨',
  'changchun': '长春',
  'hohhot': '呼和浩特',
  'nanning': '南宁',
  'guiyang': '贵阳',
  'lanzhou': '兰州',
  'yinchuan': '银川',
  'xining': '西宁',
  'lhasa': '拉萨',
  'urumqi': '乌鲁木齐',
  'hong kong': '香港',
  'macau': '澳门',
  'taipei': '台北',
  'zhuhai': '珠海',
  'dongguan': '东莞',
  'foshan': '佛山',
  'wuxi': '无锡',
  'ningbo': '宁波',
  'wenzhou': '温州',
  'quanzhou': '泉州',
  'zhongshan': '中山'
}

// 转换城市名称为中文
const toChinese = (cityName) => {
  if (!cityName) return '未知'
  const lowerName = cityName.toLowerCase().trim()
  return cityNameMap[lowerName] || cityName
}

/**
 * 通过经纬度获取城市名称（逆地理编码）
 */
export const getCityByCoords = async (lat, lng) => {
  try {
    // 使用免费的逆地理编码服务
    const response = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&accept-language=zh-CN`)
    if (response.ok) {
      const data = await response.json()
      const address = data.address || {}
      // 优先取city，其次county，再次state
      let cityName = address.city || address.county || address.state || address.province || '未知'
      // 去除“市”字后缀
      cityName = cityName.replace(/市$/, '')
      return {
        city: cityName,
        district: address.district || address.suburb || '',
        province: address.state || address.province || ''
      }
    }
  } catch (error) {
    console.error('逆地理编码失败:', error)
  }
  
  return {
    city: '未知',
    district: '',
    province: ''
  }
}

/**
 * 获取用户当前城市（通过后端API）
 */
export const getUserCity = async () => {
  try {
    const res = await request.get('/api/location/current')
    if (res.code === 200 && res.data) {
      return {
        city: res.data.city || '未知',
        region: res.data.region || '',
        country: res.data.country || '',
        lat: res.data.lat,
        lng: res.data.lng,
        isDefault: res.data.isDefault || false
      }
    }
  } catch (error) {
    console.error('后端定位失败:', error)
  }
  
  return {
    city: '未知',
    region: '',
    country: '',
    lat: null,
    lng: null
  }
}
