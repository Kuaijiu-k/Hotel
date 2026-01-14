<template>
  <div class="login-container">
    <!-- 装饰光球 -->
    <div class="circle circle-1"></div>
    <div class="circle circle-2"></div>

    <!-- 毛玻璃卡片 -->
    <div class="glass-container">
      <!-- 左侧品牌区 -->
      <div class="brand-section">
        <h1>山居</h1>
        <p>— 欢迎回家 —</p>
      </div>

      <!-- 右侧登录区 -->
      <div class="login-section">
        <h2 class="login-header">登录</h2>
        
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="username">
            <div class="input-group">
              <input
                v-model="loginForm.username"
                type="text"
                placeholder="用户名 / 手机号"
                class="glass-input"
              />
            </div>
          </el-form-item>

          <el-form-item prop="password">
            <div class="input-group">
              <input
                v-model="loginForm.password"
                :type="showPassword ? 'text' : 'password'"
                placeholder="密码"
                class="glass-input"
              />
              <span class="password-toggle" @click="showPassword = !showPassword">
                <el-icon><View v-if="!showPassword" /><Hide v-else /></el-icon>
              </span>
            </div>
          </el-form-item>

          <button 
            type="button" 
            class="btn-login" 
            :disabled="userStore.loading"
            @click="handleLogin"
          >
            {{ userStore.loading ? '登录中...' : '登 录' }}
          </button>

          <div class="footer-links">
            <a href="javascript:;" @click="goToRegister">立即注册</a>
            <a href="javascript:;">忘记密码?</a>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { validateUsername, validatePassword } from '@/utils/validate'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loginFormRef = ref(null)
const showPassword = ref(false)

// 表单数据
const loginForm = reactive({
  username: '',
  password: '',
  remember: false
})

// 表单验证规则
const loginRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { validator: validateUsername, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { validator: validatePassword, trigger: 'blur' }
  ]
}

// 登录处理
const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      const success = await userStore.login({
        username: loginForm.username,
        password: loginForm.password
      })
      
      if (success) {
        // 如果选择记住我，保存用户名
        if (loginForm.remember) {
          localStorage.setItem('rememberedUsername', loginForm.username)
        } else {
          localStorage.removeItem('rememberedUsername')
        }
        
        // 根据用户角色跳转到不同页面
        const userRole = userStore.userInfo.role
        let redirectPath = route.query.redirect
        
        if (!redirectPath) {
          // 1: 管理员, 3: 房东 -> 管理后台
          // 2: 普通用户 -> 前台预订系统
          if (userRole === 1 || userRole === 3) {
            redirectPath = '/dashboard'
          } else if (userRole === 2) {
            redirectPath = '/home'
          } else {
            redirectPath = '/dashboard'
          }
        }
        
        router.push(redirectPath)
      }
    } else {
      ElMessage.warning('请正确填写表单')
    }
  })
}

// 跳转到注册页
const goToRegister = () => {
  router.push('/register')
}

// 组件挂载时，尝试加载记住的用户名
onMounted(() => {
  const rememberedUsername = localStorage.getItem('rememberedUsername')
  if (rememberedUsername) {
    loginForm.username = rememberedUsername
    loginForm.remember = true
  }
})
</script>

<style scoped>
.login-container {
  width: 100%;
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-image: url('../assets/loginphoto2.png');
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-color: #2c3e50;
  overflow: hidden;
  position: relative;
}

/* 装饰光球 */
.circle {
  position: absolute;
  background: rgba(255, 255, 255, 0.4);
  border-radius: 50%;
  filter: blur(60px);
  z-index: 1;
  animation: float 6s ease-in-out infinite;
}

.circle-1 {
  width: 200px;
  height: 200px;
  top: 15%;
  left: 20%;
  background: #ffecd2;
}

.circle-2 {
  width: 250px;
  height: 250px;
  bottom: 10%;
  right: 20%;
  background: #fcb69f;
  animation-delay: -3s;
}

/* 毛玻璃卡片 */
.glass-container {
  position: relative;
  z-index: 10;
  width: 900px;
  height: 550px;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(15px);
  -webkit-backdrop-filter: blur(15px);
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.2);
  display: flex;
  overflow: hidden;
}

/* 左侧品牌区 */
.brand-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #fff;
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  position: relative;
}

.brand-section h1 {
  font-size: 4em;
  font-weight: 300;
  letter-spacing: 10px;
  text-shadow: 0 4px 10px rgba(0, 0, 0, 0.1);
  margin-bottom: 10px;
}

.brand-section p {
  font-size: 1.2em;
  letter-spacing: 5px;
  font-weight: 200;
  opacity: 0.9;
}

/* 右侧表单区 */
.login-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 0 60px;
  background: rgba(0, 0, 0, 0.1);
}

.login-header {
  color: #fff;
  font-size: 2em;
  margin-bottom: 40px;
  font-weight: 500;
}

/* 输入框 */
.input-group {
  position: relative;
  margin-bottom: 10px;
}

.glass-input {
  width: 100%;
  padding: 12px 0;
  font-size: 16px;
  color: #fff;
  background: transparent;
  border: none;
  border-bottom: 1px solid rgba(255, 255, 255, 0.5);
  outline: none;
  transition: 0.3s;
}

.glass-input::placeholder {
  color: rgba(255, 255, 255, 0.6);
}

.glass-input:focus {
  border-bottom: 1px solid #fff;
}

.password-toggle {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  color: rgba(255, 255, 255, 0.6);
  cursor: pointer;
  transition: 0.3s;
}

.password-toggle:hover {
  color: #fff;
}

/* 登录按钮 */
.btn-login {
  width: 100%;
  padding: 15px;
  background: rgba(255, 255, 255, 0.9);
  color: #333;
  border: none;
  border-radius: 30px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: 0.3s;
  margin-top: 20px;
  letter-spacing: 2px;
}

.btn-login:hover {
  background: #fff;
  transform: translateY(-2px);
  box-shadow: 0 5px 15px rgba(255, 255, 255, 0.3);
}

.btn-login:disabled {
  opacity: 0.7;
  cursor: not-allowed;
  transform: none;
}

/* 底部链接 */
.footer-links {
  display: flex;
  justify-content: space-between;
  margin-top: 20px;
  font-size: 14px;
}

.footer-links a {
  color: rgba(255, 255, 255, 0.7);
  text-decoration: none;
  transition: 0.3s;
}

.footer-links a:hover {
  color: #fff;
}

/* 浮动动画 */
@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-20px); }
}

/* Element Plus 样式覆盖 */
:deep(.el-form-item) {
  margin-bottom: 20px;
}

:deep(.el-form-item__error) {
  color: #ffcccc;
  padding-top: 4px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .glass-container {
    flex-direction: column;
    width: 90%;
    height: auto;
  }
  
  .brand-section {
    padding: 40px 0;
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  }
  
  .brand-section h1 {
    font-size: 2.5em;
  }
  
  .login-section {
    padding: 40px 30px;
  }
}
</style>