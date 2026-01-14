<template>
  <div class="profile-page morandi-theme">
    <div class="page-container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h2 class="page-title">个人信息</h2>
        <p class="page-subtitle">管理您的账户信息和安全设置</p>
      </div>

      <el-row :gutter="30">
        <!-- 左侧用户信息卡片 -->
        <el-col :xs="24" :sm="24" :md="8">
          <div class="user-card glass-card">
            <div class="user-info-section">
              <!-- 头像上传 -->
              <div class="avatar-upload-wrapper">
                <el-upload
                  class="avatar-uploader"
                  :show-file-list="false"
                  :http-request="handleAvatarUpload"
                  :before-upload="beforeAvatarUpload"
                  accept="image/*"
                >
                  <el-avatar :size="110" :src="avatarUrl" @error="handleAvatarError" class="user-avatar">
                    <template #default>
                      <span class="avatar-text">{{ userStore.userInfo.username?.charAt(0).toUpperCase() || 'U' }}</span>
                    </template>
                  </el-avatar>
                  <div class="upload-overlay">
                    <el-icon><Upload /></el-icon>
                    <span>更换头像</span>
                  </div>
                </el-upload>
              </div>
              <h2 class="user-name">{{ userStore.userInfo.name || userStore.userInfo.username }}</h2>
              <span class="user-role-badge">{{ getRoleName(userStore.userInfo.role) }}</span>
              
              <div class="user-stats">
                <div class="stat-item">
                  <span class="stat-label">用户名</span>
                  <span class="stat-value">{{ userStore.userInfo.username }}</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">手机号</span>
                  <span class="stat-value">{{ userStore.userInfo.phone || '未设置' }}</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">邮箱</span>
                  <span class="stat-value">{{ userStore.userInfo.email || '未设置' }}</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">注册时间</span>
                  <span class="stat-value">{{ formatDate(userStore.userInfo.createdAt) }}</span>
                </div>
              </div>
            </div>
          </div>
        </el-col>

        <!-- 右侧编辑表单 -->
        <el-col :xs="24" :sm="24" :md="16">
          <div class="edit-card glass-card">
            <div class="card-header">
              <h3>编辑资料</h3>
            </div>
            
            <el-tabs v-model="activeTab" class="morandi-tabs">
              <!-- 基本信息 -->
              <el-tab-pane label="基本信息" name="basic">
                <el-form
                  ref="profileFormRef"
                  :model="profileForm"
                  :rules="profileRules"
                  label-position="top"
                  class="profile-form"
                >
                  <el-row :gutter="20">
                    <el-col :span="12">
                      <el-form-item label="真实姓名" prop="name">
                        <el-input v-model="profileForm.name" placeholder="请输入真实姓名" class="m-input" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="手机号" prop="phone">
                        <el-input v-model="profileForm.phone" placeholder="请输入手机号" maxlength="11" class="m-input" />
                      </el-form-item>
                    </el-col>
                  </el-row>

                  <el-row :gutter="20">
                    <el-col :span="12">
                      <el-form-item label="邮箱" prop="email">
                        <el-input v-model="profileForm.email" placeholder="请输入邮箱" class="m-input" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="身份证号" prop="identityCard">
                        <el-input v-model="profileForm.identityCard" placeholder="请输入身份证号" class="m-input" />
                      </el-form-item>
                    </el-col>
                  </el-row>

                  <div class="form-actions">
                    <el-button class="action-btn primary-btn" :loading="loading" @click="handleUpdateProfile">
                      <el-icon><Check /></el-icon>
                      保存修改
                    </el-button>
                    <el-button class="action-btn" @click="resetProfileForm">重置</el-button>
                  </div>
                </el-form>
              </el-tab-pane>

              <!-- 修改密码 -->
              <el-tab-pane label="修改密码" name="password">
                <el-form
                  ref="passwordFormRef"
                  :model="passwordForm"
                  :rules="passwordRules"
                  label-position="top"
                  class="profile-form"
                >
                  <el-form-item label="原密码" prop="oldPassword">
                    <el-input
                      v-model="passwordForm.oldPassword"
                      type="password"
                      placeholder="请输入原密码"
                      show-password
                      class="m-input"
                    />
                  </el-form-item>

                  <el-form-item label="新密码" prop="newPassword">
                    <el-input
                      v-model="passwordForm.newPassword"
                      type="password"
                      placeholder="请输入新密码（至少6个字符）"
                      show-password
                      class="m-input"
                    />
                  </el-form-item>

                  <el-form-item label="确认密码" prop="confirmPassword">
                    <el-input
                      v-model="passwordForm.confirmPassword"
                      type="password"
                      placeholder="请再次输入新密码"
                      show-password
                      class="m-input"
                    />
                  </el-form-item>

                  <div class="form-actions">
                    <el-button class="action-btn warning-btn" :loading="loading" @click="handleChangePassword">
                      <el-icon><Lock /></el-icon>
                      修改密码
                    </el-button>
                    <el-button class="action-btn" @click="resetPasswordForm">重置</el-button>
                  </div>
                </el-form>
              </el-tab-pane>
            </el-tabs>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload, Check, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { updateProfile, changePassword, updateAvatar } from '@/api/user'
import { uploadImage } from '@/api/upload'
import { validatePhone, validateEmail, validateIdCard, validatePassword } from '@/utils/validate'
import { formatDateTime } from '@/utils/format'

const userStore = useUserStore()
const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

// 计算头像URL
const avatarUrl = computed(() => {
  return userStore.userInfo.avatar || defaultAvatar
})

// 头像加载失败处理
const handleAvatarError = () => {
  return true // 返回true使用默认插槽内容
}

const activeTab = ref('basic')
const loading = ref(false)
const profileFormRef = ref(null)
const passwordFormRef = ref(null)

// 个人信息表单
const profileForm = reactive({
  name: '',
  phone: '',
  email: '',
  identityCard: ''
})

// 密码表单
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 确认密码验证
const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

// 表单验证规则
const profileRules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 50, message: '姓名长度在2到50个字符之间', trigger: 'blur' }
  ],
  phone: [
    { validator: validatePhone, trigger: 'blur' }
  ],
  email: [
    { validator: validateEmail, trigger: 'blur' }
  ],
  identityCard: [
    { validator: validateIdCard, trigger: 'blur' }
  ]
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { validator: validatePassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 获取角色名称
const getRoleName = (role) => {
  const roleMap = {
    1: '管理员',
    2: '普通用户',
    3: '房东'
  }
  return roleMap[role] || '未知'
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return '未知'
  return formatDateTime(date, 'YYYY-MM-DD HH:mm')
}

// 更新个人信息
const handleUpdateProfile = async () => {
  if (!profileFormRef.value) return
  
  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await updateProfile(profileForm)
        if (res.code === 200) {
          ElMessage.success('个人信息更新成功')
          // 更新本地用户信息
          userStore.updateUserInfo(profileForm)
          // 重新获取用户信息
          await userStore.getUserProfile()
        } else {
          ElMessage.error(res.message || '更新失败')
        }
      } catch (error) {
        console.error('更新个人信息失败:', error)
        ElMessage.error('更新失败，请稍后重试')
      } finally {
        loading.value = false
      }
    }
  })
}

// 修改密码
const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await changePassword({
          oldPassword: passwordForm.oldPassword,
          newPassword: passwordForm.newPassword
        })
        
        if (res.code === 200) {
          ElMessage.success('密码修改成功，请重新登录')
          resetPasswordForm()
          // 退出登录
          setTimeout(() => {
            userStore.logout()
          }, 1500)
        } else {
          ElMessage.error(res.message || '密码修改失败')
        }
      } catch (error) {
        console.error('修改密码失败:', error)
        ElMessage.error('修改失败，请稍后重试')
      } finally {
        loading.value = false
      }
    }
  })
}

// 重置个人信息表单
const resetProfileForm = () => {
  Object.assign(profileForm, {
    name: userStore.userInfo.name || '',
    phone: userStore.userInfo.phone || '',
    email: userStore.userInfo.email || '',
    identityCard: userStore.userInfo.identityCard || ''
  })
}

// 重置密码表单
const resetPasswordForm = () => {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  if (passwordFormRef.value) {
    passwordFormRef.value.resetFields()
  }
}

// 头像上传前验证
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过2MB')
    return false
  }
  return true
}

// 自定义头像上传
const handleAvatarUpload = async ({ file }) => {
  try {
    loading.value = true
    
    // 上传到OSS
    const uploadRes = await uploadImage(file)
    if (uploadRes.code === 200) {
      const avatarUrl = uploadRes.data.url
      
      // 更新用户头像
      const res = await updateAvatar(avatarUrl)
      if (res.code === 200) {
        ElMessage.success('头像更新成功')
        // 更新本地头像
        userStore.updateUserInfo({ avatar: avatarUrl })
        // 重新获取用户信息
        await userStore.getUserProfile()
      } else {
        ElMessage.error(res.message || '头像更新失败')
      }
    } else {
      ElMessage.error(uploadRes.message || '图片上传失败')
    }
  } catch (error) {
    console.error('头像上传失败:', error)
    ElMessage.error('头像上传失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 初始化数据
onMounted(() => {
  resetProfileForm()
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

.profile-page {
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

/* 玻璃态卡片 */
.glass-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-radius: 24px;
  padding: 32px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  box-shadow: 0 15px 40px rgba(109, 106, 133, 0.08);
}

/* 用户卡片 */
.user-card {
  text-align: center;
  margin-bottom: 24px;
}

.user-info-section {
  padding: 20px 0;
}

.avatar-upload-wrapper {
  position: relative;
  display: inline-block;
  cursor: pointer;
  margin-bottom: 20px;
}

.avatar-uploader {
  position: relative;
  display: inline-block;
}

.avatar-uploader :deep(.el-upload) {
  position: relative;
  display: block;
  border-radius: 50%;
  overflow: visible;
}

.user-avatar {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  color: white;
  font-size: 36px;
  border: 4px solid rgba(255, 255, 255, 0.8);
  box-shadow: 0 8px 25px rgba(109, 106, 133, 0.25);
}

.avatar-text {
  font-size: 40px;
  font-weight: 600;
  line-height: 110px;
}

.avatar-uploader:hover .upload-overlay {
  opacity: 1;
}

.upload-overlay {
  position: absolute;
  top: 4px;
  left: 4px;
  width: 102px;
  height: 102px;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(109, 106, 133, 0.85) 0%, rgba(146, 141, 171, 0.85) 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 12px;
  font-weight: 500;
  opacity: 0;
  transition: opacity 0.3s ease;
  z-index: 10;
  pointer-events: none;
}

.upload-overlay .el-icon {
  font-size: 24px;
  margin-bottom: 4px;
}

.user-name {
  font-size: 24px;
  font-weight: 700;
  color: var(--m-purple-dark);
  margin: 0 0 10px 0;
}

.user-role-badge {
  display: inline-block;
  background: rgba(146, 141, 171, 0.15);
  color: var(--m-purple-dark);
  padding: 6px 18px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 25px;
}

/* 用户统计 */
.user-stats {
  border-top: 1px solid rgba(146, 141, 171, 0.12);
  padding-top: 20px;
}

.stat-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid rgba(146, 141, 171, 0.08);
}

.stat-item:last-child {
  border-bottom: none;
}

.stat-label {
  font-size: 14px;
  color: var(--m-text-light);
}

.stat-value {
  font-size: 14px;
  color: var(--m-text);
  font-weight: 500;
}

/* 编辑卡片 */
.edit-card .card-header {
  margin-bottom: 20px;
}

.edit-card .card-header h3 {
  font-size: 18px;
  font-weight: 600;
  color: var(--m-purple-dark);
  margin: 0;
}

/* Tab样式 */
.morandi-tabs :deep(.el-tabs__item) {
  color: var(--m-text-light);
  font-size: 15px;
  font-weight: 500;
}

.morandi-tabs :deep(.el-tabs__item.is-active) {
  color: var(--m-purple-dark);
}

.morandi-tabs :deep(.el-tabs__active-bar) {
  background-color: var(--m-purple-mid);
}

/* 表单样式 */
.profile-form {
  padding: 20px 0;
}

.profile-form :deep(.el-form-item__label) {
  color: var(--m-purple-dark);
  font-weight: 500;
  font-size: 14px;
}

.m-input :deep(.el-input__wrapper) {
  border-radius: 12px;
  box-shadow: 0 0 0 1px rgba(146, 141, 171, 0.2);
  transition: all 0.3s ease;
}

.m-input :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(146, 141, 171, 0.4);
}

.m-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(146, 141, 171, 0.5);
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid rgba(146, 141, 171, 0.1);
}

.action-btn {
  padding: 12px 28px !important;
  border-radius: 12px !important;
  font-size: 14px !important;
  font-weight: 500 !important;
  border: none !important;
  transition: all 0.3s ease;
}

.action-btn.primary-btn {
  background: linear-gradient(135deg, #928DAB 0%, #6D6A85 100%) !important;
  color: #fff !important;
}

.action-btn.primary-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(109, 106, 133, 0.3);
}

.action-btn.warning-btn {
  background: linear-gradient(135deg, #e6a23c 0%, #d99429 100%) !important;
  color: #fff !important;
}

.action-btn.warning-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(217, 148, 41, 0.3);
}

.action-btn:not(.primary-btn):not(.warning-btn) {
  background: var(--m-bg) !important;
  color: var(--m-text) !important;
}

.action-btn:not(.primary-btn):not(.warning-btn):hover {
  background: rgba(146, 141, 171, 0.15) !important;
}

/* 响应式 */
@media (max-width: 992px) {
  .user-card {
    margin-bottom: 24px;
  }
}

@media (max-width: 768px) {
  .page-container {
    padding: 20px 15px;
  }
  
  .glass-card {
    padding: 24px 20px;
  }
}
</style>
