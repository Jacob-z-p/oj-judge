/**
 * 前端路由。P0 只注册首页，业务路由仅在注释中预留。
 *
 * @author jacobzp
 */
import { createRouter, createWebHistory } from 'vue-router'
import DefaultLayout from '../layouts/DefaultLayout.vue'
import HomeView from '../views/HomeView.vue'

// 基线第 7.9 节路由全表，供 P1 对照。P0 不实现守卫，也不注册业务页。
// meta.requiresAuth / meta.roles 留到 P1。
//
// | 页面            | 路由                    | 权限                         | P0 状态        |
// | 首页探测        | /                       | 公开                         | 实现 HomeView  |
// | 题目列表        | /problems               | 公开                         | 仅注释，P1     |
// | 题目详情 / 做题 | /problems/:id           | 公开浏览，提交需登录         | 仅注释，P1     |
// | 提交记录        | /submissions            | 登录                         | 仅注释，P1     |
// | 提交详情        | /submissions/:id        | 登录                         | 仅注释，P1     |
// | 榜单            | /rankings               | 公开                         | 仅注释，P1     |
// | 登录            | /login                  | 公开                         | 不注册         |
// | 注册            | /register               | 公开                         | 不注册         |
// | 个人中心        | /profile                | 登录                         | 仅注释，P1     |
// | 管理首页        | /admin                  | 管理员                       | 不注册         |
// | 题目管理        | /admin/problems         | 管理员                       | 仅注释         |
// | 题目编辑        | /admin/problems/:id     | 管理员                       | 仅注释         |
// | 用户管理        | /admin/users            | 管理员                       | 仅注释         |
// | 无权限          | /forbidden              | 公开                         | 仅注释，P1     |
//
// P0 不注册 /login、/admin；访问未实现路径时保持当前骨架，不提前做登录页。

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: DefaultLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: HomeView,
        },
      ],
    },
  ],
})

export default router
