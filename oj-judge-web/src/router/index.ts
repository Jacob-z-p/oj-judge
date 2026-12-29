/**
 * P1 路由表与守卫。题目与管理端页面目前为占位，由 B5 替换组件。
 *
 * @author jacobzp
 */
import { createRouter, createWebHistory } from 'vue-router'
import DefaultLayout from '../layouts/DefaultLayout.vue'
import AdminLayout from '../layouts/AdminLayout.vue'
import ProblemListView from '../views/ProblemListView.vue'
import ProblemDetailView from '../views/ProblemDetailView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import ProfileView from '../views/ProfileView.vue'
import ForbiddenView from '../views/ForbiddenView.vue'
import AdminHomeView from '../views/admin/AdminHomeView.vue'
import AdminProblemListView from '../views/admin/AdminProblemListView.vue'
import AdminProblemEditView from '../views/admin/AdminProblemEditView.vue'
import { useAuthStore } from '../stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    requiresAuth?: boolean
    roles?: Array<'admin' | 'user'>
  }
}

// P1 不注册：/submissions、/submissions/:id（P2 / P3）、/rankings（P3）、/admin/users（P3）。
// /admin/problems/new 必须写在 /admin/problems/:id 之前，否则 new 会被当成题目 ID。

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: DefaultLayout,
      children: [
        {
          path: '',
          redirect: '/problems',
        },
        {
          path: 'problems',
          name: 'problem-list',
          component: ProblemListView,
        },
        {
          path: 'problems/:id',
          name: 'problem-detail',
          component: ProblemDetailView,
        },
        {
          path: 'login',
          name: 'login',
          component: LoginView,
        },
        {
          path: 'register',
          name: 'register',
          component: RegisterView,
        },
        {
          path: 'profile',
          name: 'profile',
          component: ProfileView,
          meta: { requiresAuth: true },
        },
        {
          path: 'forbidden',
          name: 'forbidden',
          component: ForbiddenView,
        },
      ],
    },
    {
      path: '/admin',
      component: AdminLayout,
      meta: { requiresAuth: true, roles: ['admin'] },
      children: [
        {
          path: '',
          name: 'admin-home',
          component: AdminHomeView,
        },
        {
          path: 'problems',
          name: 'admin-problem-list',
          component: AdminProblemListView,
        },
        {
          path: 'problems/new',
          name: 'admin-problem-new',
          component: AdminProblemEditView,
        },
        {
          path: 'problems/:id',
          name: 'admin-problem-edit',
          component: AdminProblemEditView,
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.restored) {
    await auth.restore()
  }

  const loggedIn = Boolean(auth.accessToken && auth.user)

  if ((to.name === 'login' || to.name === 'register') && loggedIn) {
    return '/problems'
  }

  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  const requiresAdmin = to.matched.some((record) => record.meta.roles?.includes('admin'))

  if (requiresAuth && !auth.accessToken) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  if (requiresAdmin && auth.user?.role !== 'admin') {
    return '/forbidden'
  }

  return true
})

export default router
