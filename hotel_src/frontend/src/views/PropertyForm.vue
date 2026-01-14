<template>
  <div class="property-form">
    <el-page-header @back="goBack" title="返回">
      <template #content>
        <span class="page-title">{{ isEdit ? '编辑房源' : '创建房源' }}</span>
      </template>
    </el-page-header>

    <el-card class="form-card">
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px">
        <!-- 基本信息 -->
        <el-divider content-position="left">基本信息</el-divider>
        
        <el-form-item label="房源名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入房源名称" maxlength="50" show-word-limit />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="所在城市" prop="city">
              <div style="display: flex; gap: 10px;">
                <el-select 
                  v-model="formData.city" 
                  placeholder="请选择或输入城市" 
                  filterable
                  no-match-text="该城市不存在"
                  no-data-text="暂无城市数据"
                  style="flex: 1"
                >
                  <el-option v-for="city in cityList" :key="city" :label="city" :value="city" />
                </el-select>
                <el-button type="primary" @click="showAddCityDialog">新建城市</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所在区域" prop="district">
              <el-input v-model="formData.district" placeholder="请输入区域" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="详细地址" prop="address">
          <el-input v-model="formData.address" placeholder="请输入详细地址" />
        </el-form-item>

        <el-form-item label="房源描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="5"
            placeholder="请输入房源描述"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <!-- 房源配置 -->
        <el-divider content-position="left">房源配置</el-divider>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="房间数量" prop="roomCount">
              <el-input-number v-model="formData.roomCount" :min="1" :max="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="卧室数量" prop="bedroomCount">
              <el-input-number v-model="formData.bedroomCount" :min="1" :max="50" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="浴室数量" prop="bathroomCount">
              <el-input-number v-model="formData.bathroomCount" :min="1" :max="50" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="可住人数" prop="capacity">
          <el-input-number v-model="formData.capacity" :min="1" :max="100" style="width: 200px" />
        </el-form-item>

        <!-- 价格设置 -->
        <el-divider content-position="left">价格设置</el-divider>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="基础价格" prop="basePrice">
              <el-input-number v-model="formData.basePrice" :min="0" :precision="2" style="width: 100%" />
              <span class="unit">元/晚</span>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="清洁费" prop="cleaningFee">
              <el-input-number v-model="formData.cleaningFee" :min="0" :precision="2" style="width: 100%" />
              <span class="unit">元</span>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="服务费" prop="serviceFee">
              <el-input-number v-model="formData.serviceFee" :min="0" :precision="2" style="width: 100%" />
              <span class="unit">元</span>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="最少入住" prop="minStay">
              <el-input-number v-model="formData.minStay" :min="1" :max="30" style="width: 100%" />
              <span class="unit">晚</span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最多入住" prop="maxStay">
              <el-input-number v-model="formData.maxStay" :min="1" :max="365" style="width: 100%" />
              <span class="unit">晚</span>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 设施选择 -->
        <el-divider content-position="left">设施选择</el-divider>

        <el-form-item label="房源设施">
          <el-checkbox-group v-model="selectedFacilities">
            <el-checkbox v-for="facility in facilityOptions" :key="facility" :value="facility">
              {{ facility }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>

        <!-- 图片上传 -->
        <el-divider content-position="left">房源图片</el-divider>

        <el-form-item label="房源图片">
          <el-upload
            :on-success="handleUploadSuccess"
            :on-error="handleUploadError"
            :on-remove="handleFileRemove"
            :before-upload="beforeUpload"
            :http-request="customUpload"
            list-type="picture-card"
            :file-list="fileList"
            multiple
            accept="image/*"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">
            <el-text type="info" size="small">支持jpg、png、gif格式，单张图片不超过5MB</el-text>
          </div>
        </el-form-item>

        <!-- 操作按钮 -->
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ isEdit ? '保存' : '创建' }}
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 新建城市对话框 -->
    <el-dialog v-model="addCityDialogVisible" title="新建城市" width="400px">
      <el-form :model="cityForm" :rules="cityRules" ref="cityFormRef" label-width="80px">
        <el-form-item label="城市名称" prop="cityName">
          <el-input v-model="cityForm.cityName" placeholder="请输入城市名称" maxlength="20" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addCityDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAddCity">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getPropertyDetail, createProperty, updateProperty, getCityList } from '@/api/property'
import { uploadImage, deleteImage } from '@/api/upload'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => route.params.id !== undefined)
const formRef = ref(null)
const submitting = ref(false)

// 新建城市相关
const addCityDialogVisible = ref(false)
const cityFormRef = ref(null)
const cityForm = reactive({
  cityName: ''
})
const cityRules = {
  cityName: [
    { required: true, message: '请输入城市名称', trigger: 'blur' },
    { min: 2, max: 20, message: '城市名称长度在2-20个字符', trigger: 'blur' }
  ]
}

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

// 设施选项
const facilityOptions = [
  'WiFi', '空调', '暖气', '电视', '洗衣机', '冰箱',
  '热水器', '厨房', '独立卫浴', '阳台', '停车位', '电梯',
  '健身房', '游泳池', '花园', '烧烤架'
]

// 表单数据
const formData = reactive({
  name: '',
  city: '',
  district: '',
  address: '',
  description: '',
  roomCount: 1,
  bedroomCount: 1,
  bathroomCount: 1,
  capacity: 2,
  basePrice: 0,
  cleaningFee: 0,
  serviceFee: 0,
  minStay: 1,
  maxStay: 30,
  facilities: '',
  images: ''
})

// 选中的设施
const selectedFacilities = ref([])

// 图片上传相关
const fileList = ref([])
const uploadedImageUrls = ref([]) // 存储已上传到OSS的URL

// 表单验证规则
const rules = {
  name: [{ required: true, message: '请输入房源名称', trigger: 'blur' }],
  city: [{ required: true, message: '请选择城市', trigger: 'change' }],
  district: [{ required: true, message: '请输入区域', trigger: 'blur' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  description: [{ required: true, message: '请输入房源描述', trigger: 'blur' }],
  roomCount: [{ required: true, message: '请输入房间数量', trigger: 'blur' }],
  bedroomCount: [{ required: true, message: '请输入卧室数量', trigger: 'blur' }],
  bathroomCount: [{ required: true, message: '请输入浴室数量', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入可住人数', trigger: 'blur' }],
  basePrice: [{ required: true, message: '请输入基础价格', trigger: 'blur' }]
}

// 获取房源详情（编辑模式）
const fetchPropertyDetail = async () => {
  try {
    const res = await getPropertyDetail(route.params.id)
    if (res.code === 200) {
      Object.assign(formData, res.data)
      
      // 解析设施
      if (res.data.facilities) {
        try {
          selectedFacilities.value = JSON.parse(res.data.facilities)
        } catch (e) {
          selectedFacilities.value = []
        }
      }
      
      // 解析图片
      if (res.data.images) {
        try {
          const images = JSON.parse(res.data.images)
          uploadedImageUrls.value = images
          // 转换为文件列表格式用于显示
          fileList.value = images.map((url, index) => ({
            uid: Date.now() + index,
            name: `image-${index + 1}`,
            status: 'success',
            url: url
          }))
        } catch (e) {
          uploadedImageUrls.value = []
          fileList.value = []
        }
      }
    }
  } catch (error) {
    ElMessage.error('获取房源详情失败')
  }
}

// 上传前验证
const beforeUpload = (file) => {
  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  
  // 验证文件大小
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过5MB')
    return false
  }
  
  return true
}

// 自定义上传逻辑
const customUpload = async (options) => {
  const { file, onProgress, onSuccess, onError } = options
  
  try {
    // 模拟上传进度
    onProgress({ percent: 50 })
    
    // 上传到OSS
    const res = await uploadImage(file)
    
    if (res.code === 200) {
      // 上传成功
      onProgress({ percent: 100 })
      uploadedImageUrls.value.push(res.data.url)
      onSuccess(res.data)
      ElMessage.success('图片上传成功')
    } else {
      onError(new Error(res.message || '上传失败'))
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    onError(error)
    ElMessage.error('上传失败')
  }
}

// 上传成功回调
const handleUploadSuccess = (response, file) => {
  // 设置文件URL
  file.url = response.url
}

// 上传失败回调
const handleUploadError = (error) => {
  console.error('上传错误:', error)
}

// 移除文件时
const handleFileRemove = async (file) => {
  // 如果有URL，从已上传列表中移除
  if (file.url) {
    const index = uploadedImageUrls.value.indexOf(file.url)
    if (index > -1) {
      uploadedImageUrls.value.splice(index, 1)
      // 可选：同时删除OSS上的文件
      try {
        await deleteImage(file.url)
      } catch (error) {
        console.error('删除OSS文件失败', error)
      }
    }
  }
}

// 提交表单
const handleSubmit = async () => {
  const valid = await formRef.value.validate()
  if (!valid) return
  
  // 验证是否至少上传了一张图片
  if (uploadedImageUrls.value.length === 0) {
    ElMessage.warning('请至少上传一张房源图片')
    return
  }

  submitting.value = true
  try {
    // 将设施和图片转为JSON字符串
    formData.facilities = JSON.stringify(selectedFacilities.value)
    formData.images = JSON.stringify(uploadedImageUrls.value)

    const res = isEdit.value
      ? await updateProperty(route.params.id, formData)
      : await createProperty(formData)

    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '保存成功' : '创建成功')
      router.push('/properties')
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

// 返回
const goBack = () => {
  router.back()
}

// 显示新建城市对话框
const showAddCityDialog = () => {
  cityForm.cityName = ''
  addCityDialogVisible.value = true
  // 清除之前的验证结果
  if (cityFormRef.value) {
    cityFormRef.value.clearValidate()
  }
}

// 添加城市
const handleAddCity = async () => {
  try {
    const valid = await cityFormRef.value.validate()
    if (!valid) return
    
    const newCity = cityForm.cityName.trim()
    
    // 检查城市是否已存在
    if (cityList.value.includes(newCity)) {
      ElMessage.warning('该城市已存在于列表中')
      return
    }
    
    // 添加到城市列表
    cityList.value.push(newCity)
    // 按字母顺序排序（中文按拼音排序）
    cityList.value.sort((a, b) => a.localeCompare(b, 'zh-CN'))
    
    // 自动选中新添加的城市
    formData.city = newCity
    
    ElMessage.success(`城市 "${newCity}" 已添加到列表`)
    addCityDialogVisible.value = false
  } catch (error) {
    console.error('添加城市失败:', error)
  }
}

onMounted(() => {
  if (isEdit.value) {
    fetchPropertyDetail()
  }
})
</script>

<style scoped>
.property-form {
  padding: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
}

.form-card {
  margin-top: 20px;
  max-width: 1200px;
}

.unit {
  margin-left: 10px;
  color: #999;
}

.upload-tip {
  margin-top: 8px;
}
</style>
