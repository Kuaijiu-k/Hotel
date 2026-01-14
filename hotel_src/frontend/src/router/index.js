import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import Layout from '@/components/Layout.vue'
import FrontLayout from '@/components/FrontLayout.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/Login.vue'),
      meta: { title: '登录', requiresAuth: false }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/Register.vue'),
      meta: { title: '注册', requiresAuth: false }
    },
    {
      path: '/',
      component: Layout,
      meta: { requiresAuth: true, allowedRoles: [1, 3] },
      children: [
        {
          path: '',
          redirect: '/dashboard'
        },
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('@/views/Dashboard.vue'),
          meta: { title: '首页看板', requiresAuth: true, allowedRoles: [1, 3] }
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('@/views/UserManagement.vue'),
          meta: { title: '用户管理', requiresAuth: true, requiresAdmin: true }
        },
        {
          path: 'properties',
          name: 'properties',
          component: () => import('@/views/PropertyList.vue'),
          meta: { title: '房源管理', requiresAuth: true }
        },
        {
          path: 'property-management',
          name: 'property-management',
          component: () => import('@/views/PropertyManagement.vue'),
          meta: { title: '民宿管理', requiresAuth: true, requiresAdmin: true }
        },
        {
          path: 'properties/create',
          name: 'property-create',
          component: () => import('@/views/PropertyForm.vue'),
          meta: { title: '创建房源', requiresAuth: true }
        },
        {
          path: 'properties/:id',
          name: 'property-detail',
          component: () => import('@/views/PropertyDetail.vue'),
          meta: { title: '房源详情', requiresAuth: true }
        },
        {
          path: 'properties/:id/edit',
          name: 'property-edit',
          component: () => import('@/views/PropertyForm.vue'),
          meta: { title: '编辑房源', requiresAuth: true }
        },
        {
          path: 'orders',
          name: 'orders',
          component: () => import('@/views/OrderManagement.vue'),
          meta: { title: '订单管理', requiresAuth: true, requiresAdmin: true }
        },
        {
          path: 'landlord-orders',
          name: 'landlord-orders',
          component: () => import('@/views/LandlordOrderManagement.vue'),
          meta: { title: '订单管理', requiresAuth: true }
        },
        {
          path: 'orders/:id',
          name: 'order-detail',
          component: () => import('@/views/OrderDetail.vue'),
          meta: { title: '订单详情', requiresAuth: true }
        },
        {
          path: 'orders/:id/payment',
          name: 'order-payment',
          component: () => import('@/views/PaymentPage.vue'),
          meta: { title: '订单支付', requiresAuth: true }
        },
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/Profile.vue'),
          meta: { title: '个人中心', requiresAuth: true }
        },
        {
          path: 'review-audit',
          name: 'review-audit',
          component: () => import('@/views/ReviewAudit.vue'),
          meta: { title: '评论审核', requiresAuth: true, requiresAdmin: true }
        }
      ]
    },
    // 用户前台路由
    {
      path: '/',
      component: FrontLayout,
      children: [
        {
          path: 'home',
          name: 'home',
          component: () => import('@/views/UserHome.vue'),
          meta: { title: '首页', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'property/:id',
          name: 'user-property-detail',
          component: () => import('@/views/UserPropertyDetail.vue'),
          meta: { title: '房源详情', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'booking',
          name: 'booking',
          component: () => import('@/views/UserBooking.vue'),
          meta: { title: '确认订单', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-orders',
          name: 'my-orders',
          component: () => import('@/views/MyOrders.vue'),
          meta: { title: '我的订单', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-orders/:id/payment',
          name: 'my-order-payment',
          component: () => import('@/views/PaymentPage.vue'),
          meta: { title: '订单支付', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-orders/:id/review',
          name: 'create-review',
          component: () => import('@/views/CreateReview.vue'),
          meta: { title: '写评论', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-orders/:id',
          name: 'my-order-detail',
          component: () => import('@/views/OrderDetail.vue'),
          meta: { title: '订单详情', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-favorites',
          name: 'my-favorites',
          component: () => import('@/views/MyFavorites.vue'),
          meta: { title: '我的收藏', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'my-reviews',
          name: 'my-reviews',
          component: () => import('@/views/MyReviews.vue'),
          meta: { title: '我的评论', requiresAuth: true, userRole: 2 }
        },
        {
          path: 'profile',
          name: 'user-profile',
          component: () => import('@/views/Profile.vue'),
          meta: { title: '个人信息', requiresAuth: true, userRole: 2 }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      redirect: to => {
        // 404页面根据用户角色跳转
        return '/login'
      }
    }
  ]
})

// 全局前置守卫
router.beforeEach((to, from, next) => {
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 民宿入住管理系统` : '民宿入住管理系统'
  
  const userStore = useUserStore()
  
  // 每次路由跳转时，检查登录状态的有效性
  const isValidLogin = userStore.checkLoginStatus()
  const userRole = userStore.userInfo?.role
  
  // 不需要认证的页面（登录/注册）
  if (to.meta.requiresAuth === false) {
    if (isValidLogin && (to.path === '/login' || to.path === '/register')) {
      // 已登录用户访问登录页，根据角色跳转
      if (userRole === 2) {
        next({ path: '/home' })
      } else {
        next({ path: '/dashboard' })
      }
      return
    }
    next()
    return
  }
  
  // 需要认证的页面
  if (!isValidLogin) {
    // 未登录，跳转到登录页
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  
  // 检查允许的角色列表
  if (to.meta.allowedRoles && !to.meta.allowedRoles.includes(userRole)) {
    // 角色不在允许列表中，跳转到对应角色的首页
    if (userRole === 2) {
      next({ path: '/home' })
    } else {
      next({ path: '/dashboard' })
    }
    return
  }
  
  // 检查是否指定了特定用户角色（前台页面）
  if (to.meta.userRole && to.meta.userRole !== userRole) {
    if (userRole === 2) {
      next({ path: '/home' })
    } else {
      next({ path: '/dashboard' })
    }
    return
  }
  
  // 检查是否需要管理员权限
  if (to.meta.requiresAdmin && userRole !== 1) {
    if (userRole === 2) {
      next({ path: '/home' })
    } else {
      next({ path: '/dashboard' })
    }
    return
  }
  
  next()
})

export default router