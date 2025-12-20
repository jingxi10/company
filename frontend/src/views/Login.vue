<template>
  <div class="tech-login-container">
    <!-- 科技网格背景 -->
    <div class="tech-grid"></div>
    
    <!-- 动态粒子背景 -->
    <div class="particles">
      <div v-for="i in 50" :key="i" class="particle" :style="getParticleStyle(i)"></div>
    </div>

    <!-- 扫描线效果 -->
    <div class="scan-line"></div>

    <!-- 登录卡片 -->
    <div class="tech-login-card">
      <!-- 霓虹标题 -->
      <div class="tech-header">
        <div class="neon-icon">
          <div class="icon-ring"></div>
          <div class="icon-core"></div>
          </div>
        <h1 class="neon-text">SYSTEM ACCESS</h1>
        <p class="subtitle-text">报单排单计划表系统</p>
        <div class="line-decoration"></div>
      </div>

      <!-- 登录表单 -->
      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        class="tech-form"
      >
        <el-form-item prop="username">
          <div class="input-wrapper">
            <el-icon class="input-icon"><User /></el-icon>
          <el-input
            v-model="loginForm.username"
              placeholder="ENTER USERNAME"
            size="large"
            clearable
              class="tech-input"
            />
          </div>
        </el-form-item>

        <el-form-item prop="password">
          <div class="input-wrapper">
            <el-icon class="input-icon"><Lock /></el-icon>
          <el-input
            v-model="loginForm.password"
            type="password"
              placeholder="ENTER PASSWORD"
            size="large"
            show-password
              class="tech-input"
            @keyup.enter="handleLogin"
            />
          </div>
        </el-form-item>

        <el-form-item>
          <el-checkbox v-model="loginForm.remember" class="tech-checkbox">
            <span class="checkbox-label">记住登录状态</span>
          </el-checkbox>
        </el-form-item>

        <el-form-item>
          <button
            type="button"
            class="tech-button"
            :class="{ 'is-loading': loading }"
            @click="handleLogin"
          >
            <span class="button-bg"></span>
            <span class="button-text">
              {{ loading ? 'ACCESSING...' : 'LOGIN' }}
            </span>
            <span class="button-glow"></span>
          </button>
        </el-form-item>
      </el-form>

      <!-- 底部信息 -->
      <div class="tech-footer">
        <div class="info-line">
          <span class="info-icon">▸</span>
          <span class="info-text">DEFAULT: admin / 123456</span>
        </div>
        <div class="status-bar">
          <span class="status-dot"></span>
          <span class="status-text">SYSTEM READY</span>
      </div>
    </div>

      <!-- 装饰线条 -->
      <div class="corner corner-tl"></div>
      <div class="corner corner-tr"></div>
      <div class="corner corner-bl"></div>
      <div class="corner corner-br"></div>
    </div>

    <!-- 版本信息 -->
    <div class="version-info">
      <span>VERSION 1.0.0</span>
      <span class="separator">|</span>
      <span>© 2025 TECH SYSTEM</span>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: '',
  remember: false
})

const loginRules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

// 生成随机粒子样式
const getParticleStyle = (index) => {
  const size = Math.random() * 3 + 1
  const left = Math.random() * 100
  const animationDuration = Math.random() * 10 + 5
  const animationDelay = Math.random() * 5
  
  return {
    width: `${size}px`,
    height: `${size}px`,
    left: `${left}%`,
    animationDuration: `${animationDuration}s`,
    animationDelay: `${animationDelay}s`
  }
}

const handleLogin = async () => {
  try {
    await loginFormRef.value.validate()
    
    loading.value = true

    await new Promise(resolve => setTimeout(resolve, 1500))

    if (loginForm.username === 'admin' && loginForm.password === '123456') {
      userStore.login({
        username: loginForm.username,
        token: 'tech-token-' + Date.now(),
        remember: loginForm.remember
      })

      ElMessage.success({
        message: '登录成功，系统已就绪！',
        duration: 2000
      })

      setTimeout(() => {
        router.push('/order-plan/order-company')
      }, 500)
    } else {
      ElMessage.error('访问被拒绝：账号或密码错误！')
    }
  } catch (error) {
    console.error('登录失败:', error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* 容器 */
.tech-login-container {
  position: relative;
  width: 100%;
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #e3f2fd 0%, #bbdefb 50%, #90caf9 100%);
  overflow: hidden;
}

/* 科技网格背景 */
.tech-grid {
  position: absolute;
  width: 100%;
  height: 100%;
  background-image: 
    linear-gradient(rgba(25, 118, 210, 0.15) 1px, transparent 1px),
    linear-gradient(90deg, rgba(25, 118, 210, 0.15) 1px, transparent 1px);
  background-size: 50px 50px;
  animation: gridMove 20s linear infinite;
}

@keyframes gridMove {
  0% {
    transform: translateY(0);
  }
  100% {
    transform: translateY(50px);
  }
}

/* 粒子效果 */
.particles {
  position: absolute;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.particle {
  position: absolute;
  background: rgba(25, 118, 210, 0.5);
  border-radius: 50%;
  box-shadow: 0 0 10px rgba(25, 118, 210, 0.8);
  animation: particleFloat linear infinite;
}

@keyframes particleFloat {
  0% {
    transform: translateY(100vh) translateX(0);
    opacity: 0;
  }
  10% {
    opacity: 1;
}
  90% {
    opacity: 1;
  }
  100% {
    transform: translateY(-100px) translateX(50px);
    opacity: 0;
}
}

/* 扫描线 */
.scan-line {
  position: absolute;
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, 
    transparent,
    rgba(25, 118, 210, 0.6),
    transparent
  );
  box-shadow: 0 0 10px rgba(25, 118, 210, 0.4);
  animation: scan 4s linear infinite;
}

@keyframes scan {
  0% {
    top: -2px;
  }
  100% {
    top: 100%;
  }
}

/* 登录卡片 */
.tech-login-card {
  position: relative;
  width: 450px;
  padding: 50px 45px;
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(20px);
  border: 2px solid rgba(25, 118, 210, 0.3);
  border-radius: 15px;
  box-shadow: 
    0 8px 32px rgba(25, 118, 210, 0.15),
    inset 0 0 60px rgba(255, 255, 255, 0.3);
  animation: cardAppear 0.8s ease-out;
  z-index: 10;
}

@keyframes cardAppear {
  from {
    opacity: 0;
    transform: translateY(50px) scale(0.9);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* 装饰角 */
.corner {
  position: absolute;
  width: 20px;
  height: 20px;
  border: 2px solid #1976d2;
}

.corner-tl {
  top: -1px;
  left: -1px;
  border-right: none;
  border-bottom: none;
}

.corner-tr {
  top: -1px;
  right: -1px;
  border-left: none;
  border-bottom: none;
}

.corner-bl {
  bottom: -1px;
  left: -1px;
  border-right: none;
  border-top: none;
}

.corner-br {
  bottom: -1px;
  right: -1px;
  border-left: none;
  border-top: none;
}

/* 头部 */
.tech-header {
  text-align: center;
  margin-bottom: 40px;
}

.neon-icon {
  position: relative;
  width: 80px;
  height: 80px;
  margin: 0 auto 25px;
}

.icon-ring {
  position: absolute;
  width: 100%;
  height: 100%;
  border: 3px solid #1976d2;
  border-radius: 50%;
  animation: rotate 3s linear infinite;
  box-shadow: 
    0 0 20px rgba(25, 118, 210, 0.4),
    inset 0 0 20px rgba(25, 118, 210, 0.2);
}

.icon-core {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 40px;
  height: 40px;
  background: radial-gradient(circle, #1976d2 0%, transparent 70%);
  border-radius: 50%;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

@keyframes pulse {
  0%, 100% {
    transform: translate(-50%, -50%) scale(1);
    opacity: 1;
  }
  50% {
    transform: translate(-50%, -50%) scale(1.2);
    opacity: 0.7;
  }
}

.neon-text {
  font-size: 32px;
  font-weight: 700;
  letter-spacing: 4px;
  color: #1976d2;
  text-shadow: 
    0 2px 10px rgba(25, 118, 210, 0.3),
    0 4px 20px rgba(25, 118, 210, 0.2);
  margin: 0 0 10px 0;
  animation: textGlow 2s ease-in-out infinite;
}

@keyframes textGlow {
  0%, 100% {
    text-shadow: 
      0 2px 10px rgba(25, 118, 210, 0.3),
      0 4px 20px rgba(25, 118, 210, 0.2);
  }
  50% {
    text-shadow: 
      0 2px 15px rgba(25, 118, 210, 0.5),
      0 4px 25px rgba(25, 118, 210, 0.3);
  }
}

.subtitle-text {
  font-size: 14px;
  color: rgba(25, 118, 210, 0.7);
  letter-spacing: 2px;
  margin: 0;
}

.line-decoration {
  width: 60px;
  height: 2px;
  background: linear-gradient(90deg, transparent, #1976d2, transparent);
  margin: 20px auto 0;
}

/* 表单 */
.tech-form {
  margin-top: 35px;
}

.tech-form :deep(.el-form-item) {
  margin-bottom: 25px;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 15px;
  font-size: 18px;
  color: #1976d2;
  z-index: 1;
}

.tech-input :deep(.el-input__wrapper) {
  padding: 12px 15px 12px 45px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(25, 118, 210, 0.3);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(25, 118, 210, 0.1);
  transition: all 0.3s;
}

.tech-input :deep(.el-input__wrapper:hover) {
  border-color: rgba(25, 118, 210, 0.5);
  box-shadow: 0 2px 12px rgba(25, 118, 210, 0.2);
}

.tech-input :deep(.el-input__wrapper.is-focus) {
  border-color: #1976d2;
  box-shadow: 0 2px 16px rgba(25, 118, 210, 0.3);
}

.tech-input :deep(.el-input__inner) {
  color: #333;
  font-size: 14px;
  letter-spacing: 1px;
}

.tech-input :deep(.el-input__inner::placeholder) {
  color: rgba(25, 118, 210, 0.4);
  font-size: 12px;
  letter-spacing: 2px;
}

/* 复选框 */
.tech-checkbox {
  color: #666;
}

.checkbox-label {
  font-size: 13px;
  letter-spacing: 1px;
}

.tech-checkbox :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background-color: #1976d2;
  border-color: #1976d2;
}

.tech-checkbox :deep(.el-checkbox__inner) {
  border-color: rgba(25, 118, 210, 0.4);
  background: rgba(255, 255, 255, 0.5);
}

/* 登录按钮 */
.tech-button {
  position: relative;
  width: 100%;
  height: 50px;
  background: linear-gradient(135deg, #1976d2 0%, #42a5f5 100%);
  border: 2px solid #1976d2;
  border-radius: 8px;
  cursor: pointer;
  overflow: hidden;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(25, 118, 210, 0.3);
}

.button-bg {
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.3), transparent);
  transition: left 0.5s;
}

.tech-button:hover .button-bg {
  left: 100%;
}

.button-text {
  position: relative;
  display: block;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 3px;
  color: #fff;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
  z-index: 1;
}

.button-glow {
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.2) 0%, transparent 70%);
  opacity: 0;
  transition: opacity 0.3s;
}

.tech-button:hover .button-glow {
  opacity: 1;
}

.tech-button:hover {
  box-shadow: 
    0 6px 25px rgba(25, 118, 210, 0.4),
    0 0 30px rgba(25, 118, 210, 0.2);
  transform: translateY(-2px);
}

.tech-button:active {
  transform: translateY(0);
}

.tech-button.is-loading {
  pointer-events: none;
  opacity: 0.7;
}

.tech-button.is-loading .button-text {
  animation: textBlink 1s infinite;
}

@keyframes textBlink {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

/* 底部信息 */
.tech-footer {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid rgba(0, 255, 255, 0.2);
}

.info-line {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 15px;
}

.info-icon {
  color: #1976d2;
  font-size: 14px;
  margin-right: 8px;
}

.info-text {
  font-size: 12px;
  color: rgba(25, 118, 210, 0.7);
  letter-spacing: 1px;
  font-family: 'Courier New', monospace;
}

.status-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.status-dot {
  width: 8px;
  height: 8px;
  background: #4caf50;
  border-radius: 50%;
  box-shadow: 0 0 10px rgba(76, 175, 80, 0.6);
  animation: statusBlink 2s infinite;
}

@keyframes statusBlink {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.3;
  }
}

.status-text {
  font-size: 11px;
  color: #4caf50;
  letter-spacing: 2px;
  font-weight: 600;
}

/* 版本信息 */
.version-info {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 15px;
  font-size: 11px;
  color: rgba(25, 118, 210, 0.5);
  letter-spacing: 1px;
  z-index: 1;
}

.separator {
  color: rgba(25, 118, 210, 0.3);
}

/* 响应式 */
@media (max-width: 500px) {
  .tech-login-card {
    width: 90%;
    padding: 40px 30px;
  }
  
  .neon-text {
    font-size: 24px;
    letter-spacing: 2px;
  }
}
</style>
