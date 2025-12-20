import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/order-plan/order-company'
    },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { title: '登录', requiresAuth: false }
    },
    {
      path: '/order-plan',
      redirect: '/order-plan/order-company',
      meta: { requiresAuth: true },
      children: [
        {
          path: 'order-company',
          name: 'OrderCompany',
          component: () => import('@/views/OrderCompany.vue'),
          meta: { title: '报单公司', requiresAuth: true }
        },
        {
          path: 'quota-company',
          name: 'QuotaCompany',
          component: () => import('@/views/QuotaCompany.vue'),
          meta: { title: '提额公司', requiresAuth: true }
        }
      ]
    },
    {
      path: '/company-management',
      redirect: '/order-company-management',
      meta: { requiresAuth: true }
    },
    {
      path: '/order-company-management',
      name: 'OrderCompanyManagement',
      component: () => import('@/views/CompanyManagement.vue'),
      meta: { title: '报单公司管理', requiresAuth: true }
    },
    {
      path: '/scheduling-company-management',
      name: 'SchedulingCompanyManagement',
      component: () => import('@/views/SchedulingCompanyManagement.vue'),
      meta: { title: '排单公司管理', requiresAuth: true }
    },
    {
      path: '/auto-match',
      name: 'AutoMatch',
      component: () => import('@/views/AutoMatch.vue'),
      meta: { title: '自动排公司', requiresAuth: true }
    },
    {
      path: '/contract-management',
      name: 'ContractManagement',
      component: () => import('@/views/ContractManagement.vue'),
      meta: { title: '合同管理', requiresAuth: true }
    },
    {
      path: '/scheduling-plan',
      redirect: '/scheduling-plan/server01',
      meta: { requiresAuth: true }
    },
    {
      path: '/scheduling-plan/:serverCode',
      name: 'SchedulingPlan',
      component: () => import('@/views/SchedulingPlan.vue'),
      meta: { title: '排单计划表', requiresAuth: true }
    },
    {
      path: '/settings',
      name: 'Settings',
      component: () => import('@/views/Settings.vue'),
      meta: { title: '设置', requiresAuth: true }
    }
  ]
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  
  // 初始化用户状态
  userStore.init()
  
  // 判断是否需要登录
  const requiresAuth = to.matched.some(record => record.meta.requiresAuth !== false)
  
  if (requiresAuth && !userStore.isLoggedIn) {
    // 需要登录但未登录，跳转到登录页
    next('/login')
  } else if (to.path === '/login' && userStore.isLoggedIn) {
    // 已登录访问登录页，跳转到首页
    next('/order-plan/order-company')
  } else {
    next()
  }
})

export default router

