<template>
  <div v-show="isLoginPage" class="login-wrapper">
    <router-view />
  </div>
  
  <el-container v-show="!isLoginPage" class="app-container">
    <!-- 顶部导航栏 -->
    <el-header class="app-header">
      <div class="header-left">
        <!-- 品牌标识 -->
        <div class="header-logo">
          <div class="logo-icon">
            <span class="logo-x">报</span>
          </div>
          <div class="logo-text">报单排单系统</div>
        </div>
        
        <!-- 面包屑导航 -->
        <div class="breadcrumb-container">
          <el-breadcrumb separator="/" class="breadcrumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="breadcrumbItems.length > 0">
              {{ breadcrumbItems[0] }}
            </el-breadcrumb-item>
            <el-breadcrumb-item v-if="breadcrumbItems.length > 1">
              {{ breadcrumbItems[1] }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
      </div>
      
      <!-- 右侧操作区 -->
      <div class="header-right">
        <div class="header-icons">
          <el-icon class="header-icon" title="全屏"><FullScreen /></el-icon>
          <el-icon class="header-icon" title="设置"><Setting /></el-icon>
          <el-icon class="header-icon" title="锁定"><Lock /></el-icon>
          <el-icon class="header-icon" title="通知"><Bell /></el-icon>
        </div>
        
        <!-- 用户信息 -->
        <div v-if="userStore.isLoggedIn" class="user-info">
          <el-dropdown @command="handleCommand">
            <span class="user-dropdown">
              <span class="username">{{ userStore.username || '用户' }}</span>
              <el-icon class="dropdown-icon"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu class="tech-dropdown">
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出登录</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>

    <el-container>
      <!-- 左侧菜单 -->
      <el-aside width="220px" class="app-aside">
        <el-menu
          :default-active="activeMenu"
          :default-openeds="['system-management']"
          @select="handleMenuSelect"
          class="sidebar-menu"
        >
          <el-sub-menu index="system-management">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>系统管理</span>
            </template>
            
            <!-- 排单管理 -->
            <el-sub-menu index="scheduling-management">
              <template #title>
                <span>排单管理</span>
              </template>
              <el-menu-item index="/scheduling-company-management">
                <el-icon><OfficeBuilding /></el-icon>
                <span>排单公司管理</span>
              </el-menu-item>
              <el-menu-item index="/scheduling-plan">
                <el-icon><Calendar /></el-icon>
                <span>排单计划表</span>
              </el-menu-item>
            </el-sub-menu>
            
            <!-- 报单管理 -->
            <el-sub-menu index="order-management">
              <template #title>
                <span>报单管理</span>
              </template>
              <el-menu-item index="/order-plan/order-company">
                <el-icon><Document /></el-icon>
                <span>报单公司</span>
              </el-menu-item>
              <el-menu-item index="/order-plan/quota-company">
                <el-icon><Document /></el-icon>
                <span>提额公司</span>
              </el-menu-item>
              <el-menu-item index="/order-company-management">
                <el-icon><OfficeBuilding /></el-icon>
                <span>报单公司管理</span>
              </el-menu-item>
            </el-sub-menu>
          </el-sub-menu>
          
          <el-menu-item index="/auto-match">
            <el-icon><MagicStick /></el-icon>
            <span>自动排公司</span>
          </el-menu-item>
          
          <el-menu-item index="/contract-management">
            <el-icon><Document /></el-icon>
            <span>合同管理</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <el-main class="app-main">
        <div class="main-content">
          <router-view :key="$route.path" />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { ArrowDown, SwitchButton, Document, Calendar, OfficeBuilding, Setting, MagicStick, FullScreen, Lock, Bell } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const activeMenu = ref('/order-plan/order-company')

// 判断是否是登录页
const isLoginPage = computed(() => route.path === '/login')

// 面包屑数据
const breadcrumbItems = computed(() => {
  const path = route.path
  const items = []
  
  if (path.startsWith('/order-plan')) {
    items.push('报单管理')
    if (path.includes('order-company')) {
      items.push('报单公司')
    } else if (path.includes('quota-company')) {
      items.push('提额公司')
    }
  } else if (path.startsWith('/scheduling-plan')) {
    items.push('排单管理')
    items.push('排单计划表')
  } else if (path.startsWith('/order-company-management')) {
    items.push('报单管理')
    items.push('报单公司管理')
  } else if (path.startsWith('/scheduling-company-management')) {
    items.push('排单管理')
    items.push('排单公司管理')
  } else if (path.startsWith('/auto-match')) {
    items.push('自动排公司')
  } else if (path.startsWith('/contract-management')) {
    items.push('合同管理')
  }
  
  return items
})

// 监听路由变化，更新激活菜单
watch(() => route.path, (newPath) => {
  if (newPath.startsWith('/order-plan/order-company')) {
    activeMenu.value = '/order-plan/order-company'
  } else if (newPath.startsWith('/order-plan/quota-company')) {
    activeMenu.value = '/order-plan/quota-company'
  } else if (newPath.startsWith('/scheduling-plan')) {
    activeMenu.value = '/scheduling-plan'
  } else if (newPath.startsWith('/order-company-management')) {
    activeMenu.value = '/order-company-management'
  } else if (newPath.startsWith('/scheduling-company-management')) {
    activeMenu.value = '/scheduling-company-management'
  } else if (newPath.startsWith('/auto-match')) {
    activeMenu.value = '/auto-match'
  } else if (newPath.startsWith('/contract-management')) {
    activeMenu.value = '/contract-management'
  }
}, { immediate: true })

  const handleMenuSelect = (index) => {
  activeMenu.value = index
  if (index === '/scheduling-plan') {
    router.push('/scheduling-plan/server01')
  } else {
    router.push(index)
  }
}

// 处理用户菜单命令
const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm(
      '确定要退出登录吗？',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    ).then(() => {
      userStore.logout()
      ElMessage.success('已退出登录')
      router.push('/login')
    }).catch(() => {})
  }
}
</script>

<style scoped>
.login-wrapper {
  width: 100%;
  height: 100vh;
}

.app-container {
  position: relative;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f0f2f5;
}

.app-header {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f5f5f5;
  border-bottom: 1px solid #e0e0e0;
  padding: 0 20px;
  height: 60px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 30px;
  flex: 1;
}

.header-logo {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
  background: linear-gradient(135deg, #4caf50 0%, #f06292 50%, #2196f3 100%);
}

.logo-x {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
}

.logo-text {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  letter-spacing: 1px;
}

.breadcrumb-container {
  flex: 1;
}

.breadcrumb {
  font-size: 14px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 15px;
}

.header-icons {
  display: flex;
  align-items: center;
  gap: 15px;
}

.header-icon {
  font-size: 18px;
  color: #666;
  cursor: pointer;
  transition: color 0.3s;
}

.header-icon:hover {
  color: #2196f3;
}

.user-info {
  margin-left: auto;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 4px;
  transition: all 0.3s;
}

.user-dropdown:hover {
  background: rgba(0, 0, 0, 0.05);
}

.username {
  font-size: 14px;
  color: #333;
}

.dropdown-icon {
  color: #666;
  font-size: 12px;
  transition: transform 0.3s;
}

.user-dropdown:hover .dropdown-icon {
  transform: translateY(2px);
}

.app-aside {
  position: sticky;
  top: 0;
  background: #545c64;
  height: calc(100vh - 60px);
  overflow-y: auto;
  overflow-x: hidden;
  align-self: flex-start;
  width: 220px;
}

.sidebar-menu {
  border-right: none;
  background: #545c64;
  width: 100%;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title) {
  color: rgba(255, 255, 255, 0.7);
  height: 50px;
  line-height: 50px;
  margin: 0;
  padding: 0 20px !important;
}

.sidebar-menu :deep(.el-menu-item:hover),
.sidebar-menu :deep(.el-sub-menu__title:hover) {
  background-color: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background-color: #409eff;
  color: #fff;
}

.sidebar-menu :deep(.el-sub-menu) {
  margin: 0;
}

.sidebar-menu :deep(.el-sub-menu .el-menu) {
  background-color: #1f2d3d;
}

.sidebar-menu :deep(.el-sub-menu .el-menu-item) {
  background-color: #1f2d3d;
  padding-left: 50px !important;
  height: 50px;
  line-height: 50px;
}

.sidebar-menu :deep(.el-sub-menu .el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.1);
}

.sidebar-menu :deep(.el-sub-menu .el-menu-item.is-active) {
  background-color: #409eff;
  color: #fff;
}

.sidebar-menu :deep(.el-icon) {
  color: rgba(255, 255, 255, 0.7);
  margin-right: 8px;
  font-size: 16px;
  width: 16px;
  height: 16px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.sidebar-menu :deep(.el-icon svg) {
  width: 16px;
  height: 16px;
  display: block;
}

.sidebar-menu :deep(.el-menu-item.is-active .el-icon),
.sidebar-menu :deep(.el-sub-menu__title:hover .el-icon),
.sidebar-menu :deep(.el-sub-menu .el-menu-item.is-active .el-icon) {
  color: #fff;
}

.sidebar-menu :deep(.el-sub-menu__title) {
  display: flex;
  align-items: center;
}

.sidebar-menu :deep(.el-menu-item) {
  display: flex;
  align-items: center;
}

.app-main {
  position: relative;
  background: #f0f2f5;
  padding: 0;
  overflow-y: auto;
  flex: 1;
  height: calc(100vh - 60px);
  z-index: 1;
}

.main-content {
  padding: 20px;
  min-height: 100%;
  background: #fff;
  margin: 20px;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

/* 滚动条样式 */
.app-aside::-webkit-scrollbar {
  width: 6px;
}

.app-aside::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.05);
}

.app-aside::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
  border-radius: 3px;
}

.app-aside::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.3);
}

.app-main::-webkit-scrollbar {
  width: 8px;
}

.app-main::-webkit-scrollbar-track {
  background: rgba(0, 0, 0, 0.05);
}

.app-main::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 4px;
}

.app-main::-webkit-scrollbar-thumb:hover {
  background: rgba(0, 0, 0, 0.3);
}
</style>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', 'Helvetica Neue', Helvetica, Arial, sans-serif;
  background: #e3f2fd;
  color: #333333;
}

#app {
  height: 100vh;
  overflow: hidden;
}

/* Element Plus 组件科技风格覆盖 */
.el-card {
  background: rgba(255, 255, 255, 0.85) !important;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  border-radius: 12px !important;
  box-shadow: 
    0 8px 32px rgba(33, 150, 243, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.8) !important;
  transition: all 0.3s;
}

.el-card:hover {
  border-color: rgba(33, 150, 243, 0.5) !important;
  box-shadow: 
    0 12px 40px rgba(33, 150, 243, 0.25),
    0 0 30px rgba(33, 150, 243, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.9) !important;
}

.el-card__header {
  background: rgba(33, 150, 243, 0.08) !important;
  border-bottom: 1px solid rgba(33, 150, 243, 0.3) !important;
  color: #1976d2 !important;
  font-weight: 600;
  letter-spacing: 1px;
  padding: 18px 20px;
}

.el-card__body {
  color: rgba(51, 51, 51, 0.9) !important;
}

.el-table {
  background: transparent !important;
  color: rgba(51, 51, 51, 0.9) !important;
}

.el-table th.el-table__cell {
  background: rgba(33, 150, 243, 0.12) !important;
  color: #1976d2 !important;
  border-bottom: 1px solid rgba(33, 150, 243, 0.3) !important;
  font-weight: 600;
  letter-spacing: 1px;
  padding: 15px 0;
}

.el-table tr {
  background: transparent !important;
}

.el-table td.el-table__cell {
  border-bottom: 1px solid rgba(33, 150, 243, 0.1) !important;
  color: rgba(51, 51, 51, 0.8) !important;
  padding: 15px 0;
}

.el-table tr:hover > td {
  background: rgba(33, 150, 243, 0.08) !important;
}

.el-table--striped .el-table__body tr.el-table__row--striped td {
  background: rgba(33, 150, 243, 0.03) !important;
}

.el-button {
  border-radius: 6px;
  font-weight: 500;
  letter-spacing: 1px;
  transition: all 0.3s;
}

.el-button--primary {
  background: linear-gradient(135deg, #2196f3 0%, #1976d2 100%) !important;
  border: 1px solid rgba(33, 150, 243, 0.5) !important;
  color: #ffffff !important;
  box-shadow: 0 4px 15px rgba(33, 150, 243, 0.3);
}

.el-button--primary:hover {
  box-shadow: 0 6px 25px rgba(33, 150, 243, 0.4) !important;
  transform: translateY(-2px);
  border-color: rgba(33, 150, 243, 0.8) !important;
}

.el-button--primary:active {
  transform: translateY(0);
}

.el-button--danger {
  background: linear-gradient(135deg, #f44336 0%, #d32f2f 100%) !important;
  border-color: rgba(244, 67, 54, 0.5) !important;
  color: #ffffff !important;
  box-shadow: 0 4px 15px rgba(244, 67, 54, 0.3);
}

.el-button--danger:hover {
  box-shadow: 0 6px 25px rgba(244, 67, 54, 0.5) !important;
  transform: translateY(-2px);
}

.el-button--default {
  background: rgba(33, 150, 243, 0.1) !important;
  border-color: rgba(33, 150, 243, 0.3) !important;
  color: rgba(25, 118, 210, 0.9) !important;
}

.el-button--default:hover {
  background: rgba(33, 150, 243, 0.2) !important;
  border-color: rgba(33, 150, 243, 0.5) !important;
  color: #2196f3 !important;
}

.el-input__wrapper {
  background: rgba(255, 255, 255, 0.9) !important;
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  box-shadow: 0 2px 8px rgba(33, 150, 243, 0.1) !important;
  border-radius: 6px;
  transition: all 0.3s;
}

.el-input__wrapper:hover {
  border-color: rgba(33, 150, 243, 0.5) !important;
  box-shadow: 0 4px 12px rgba(33, 150, 243, 0.2) !important;
}

.el-input__wrapper.is-focus {
  border-color: #2196f3 !important;
  box-shadow: 0 4px 20px rgba(33, 150, 243, 0.3) !important;
}

.el-input__inner {
  color: rgba(51, 51, 51, 0.9) !important;
}

.el-input__inner::placeholder {
  color: rgba(51, 51, 51, 0.4) !important;
}

.el-select__wrapper {
  background: rgba(255, 255, 255, 0.9) !important;
  border-color: rgba(33, 150, 243, 0.3) !important;
  border-radius: 6px;
}

.el-select__wrapper:hover {
  border-color: rgba(33, 150, 243, 0.5) !important;
}

.el-select-dropdown {
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  box-shadow: 0 8px 32px rgba(33, 150, 243, 0.2) !important;
}

.el-select-dropdown__item {
  color: rgba(51, 51, 51, 0.8) !important;
}

.el-select-dropdown__item:hover {
  background: rgba(33, 150, 243, 0.15) !important;
  color: #2196f3 !important;
}

.el-select-dropdown__item.selected {
  background: rgba(33, 150, 243, 0.2) !important;
  color: #2196f3 !important;
  font-weight: 600;
}

.el-pagination {
  color: rgba(51, 51, 51, 0.8) !important;
}

.el-pagination button {
  background: rgba(255, 255, 255, 0.9) !important;
  color: rgba(25, 118, 210, 0.8) !important;
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  border-radius: 6px;
}

.el-pagination button:hover {
  background: rgba(33, 150, 243, 0.15) !important;
  color: #2196f3 !important;
  border-color: rgba(33, 150, 243, 0.5) !important;
}

.el-pagination button:disabled {
  background: rgba(255, 255, 255, 0.5) !important;
  color: rgba(51, 51, 51, 0.3) !important;
  border-color: rgba(33, 150, 243, 0.1) !important;
}

.el-pagination .el-pager li {
  background: rgba(255, 255, 255, 0.9) !important;
  color: rgba(51, 51, 51, 0.8) !important;
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  border-radius: 6px;
  margin: 0 2px;
}

.el-pagination .el-pager li:hover {
  color: #2196f3 !important;
  background: rgba(33, 150, 243, 0.15) !important;
  border-color: rgba(33, 150, 243, 0.5) !important;
}

.el-pagination .el-pager li.is-active {
  background: linear-gradient(135deg, #2196f3 0%, #1976d2 100%) !important;
  color: #ffffff !important;
  font-weight: 600;
  box-shadow: 0 4px 15px rgba(33, 150, 243, 0.4);
  border-color: rgba(33, 150, 243, 0.8) !important;
}

/* 滚动条全局样式 */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: rgba(33, 150, 243, 0.05);
}

::-webkit-scrollbar-thumb {
  background: rgba(33, 150, 243, 0.3);
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: rgba(33, 150, 243, 0.5);
}

/* Tag 标签样式优化 */
.el-tag {
  border: 1px solid !important;
  font-weight: 500;
  border-radius: 4px;
  backdrop-filter: blur(10px);
}

.el-tag.el-tag--success {
  background: rgba(76, 175, 80, 0.2) !important;
  border-color: rgba(76, 175, 80, 0.5) !important;
  color: #81c784 !important;
}

.el-tag.el-tag--warning {
  background: rgba(255, 152, 0, 0.2) !important;
  border-color: rgba(255, 152, 0, 0.5) !important;
  color: #ffb74d !important;
}

.el-tag.el-tag--info {
  background: rgba(158, 158, 158, 0.2) !important;
  border-color: rgba(158, 158, 158, 0.5) !important;
  color: #bdbdbd !important;
}

.el-tag.el-tag--danger {
  background: rgba(244, 67, 54, 0.2) !important;
  border-color: rgba(244, 67, 54, 0.5) !important;
  color: #ef5350 !important;
}

/* Dialog 弹窗样式 */
.el-dialog {
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  box-shadow: 
    0 12px 48px rgba(33, 150, 243, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.8) !important;
  border-radius: 12px;
}

.el-dialog__header {
  background: rgba(33, 150, 243, 0.08);
  border-bottom: 1px solid rgba(33, 150, 243, 0.3);
  padding: 20px 24px;
}

.el-dialog__title {
  color: #1976d2 !important;
  font-weight: 600;
  letter-spacing: 1px;
}

.el-dialog__body {
  color: rgba(51, 51, 51, 0.9) !important;
  padding: 24px;
}

.el-dialog__headerbtn {
  top: 20px;
  right: 20px;
}

.el-dialog__close {
  color: rgba(51, 51, 51, 0.7) !important;
  font-size: 20px;
}

.el-dialog__close:hover {
  color: #2196f3 !important;
}

/* Dropdown 下拉菜单样式 */
.tech-dropdown {
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  box-shadow: 0 8px 32px rgba(33, 150, 243, 0.2) !important;
  border-radius: 8px;
  padding: 8px 0;
}

.tech-dropdown .el-dropdown-menu__item {
  color: rgba(51, 51, 51, 0.8) !important;
  padding: 12px 20px;
  transition: all 0.3s;
}

.tech-dropdown .el-dropdown-menu__item:hover {
  background: rgba(33, 150, 243, 0.15) !important;
  color: #2196f3 !important;
}

.tech-dropdown .el-dropdown-menu__item .el-icon {
  color: #2196f3;
  margin-right: 8px;
}

/* Message 消息提示样式 */
.el-message {
  background: rgba(255, 255, 255, 0.95) !important;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(33, 150, 243, 0.3) !important;
  box-shadow: 0 8px 32px rgba(33, 150, 243, 0.2) !important;
  color: rgba(51, 51, 51, 0.9) !important;
}

.el-message--success {
  border-color: rgba(76, 175, 80, 0.5) !important;
}

.el-message--error {
  border-color: rgba(244, 67, 54, 0.5) !important;
}

.el-message--warning {
  border-color: rgba(255, 152, 0, 0.5) !important;
}

/* Loading 加载样式 */
.el-loading-mask {
  background: rgba(255, 255, 255, 0.8) !important;
  backdrop-filter: blur(10px);
}

.el-loading-spinner .path {
  stroke: #2196f3 !important;
}

/* Checkbox 复选框样式 */
.el-checkbox__input.is-checked .el-checkbox__inner {
  background-color: #2196f3 !important;
  border-color: #2196f3 !important;
}

.el-checkbox__inner {
  border-color: rgba(33, 150, 243, 0.5) !important;
  background: rgba(255, 255, 255, 0.9) !important;
}

.el-checkbox__label {
  color: rgba(51, 51, 51, 0.8) !important;
}
</style>

