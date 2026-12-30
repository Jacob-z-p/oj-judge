<!--
  管理端布局：侧栏含管理首页、题目管理与提交管理。不改路由守卫。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeMenu = computed(() => {
  if (route.path.startsWith('/admin/problems')) {
    return '/admin/problems'
  }
  if (route.path.startsWith('/admin/submissions')) {
    return '/admin/submissions'
  }
  return '/admin'
})

async function onLogout() {
  await auth.logout()
  await router.push('/problems')
}
</script>

<template>
  <el-container class="admin-layout">
    <el-header class="admin-header">
      <router-link
        class="brand"
        to="/admin"
      >
        oj-judge 管理
      </router-link>
      <nav class="nav">
        <router-link to="/problems">
          返回题目
        </router-link>
        <span>{{ auth.user?.nickname }}</span>
        <el-button
          link
          class="logout"
          @click="onLogout"
        >
          退出
        </el-button>
      </nav>
    </el-header>
    <el-container>
      <el-aside
        class="admin-aside"
        width="200px"
      >
        <el-menu
          router
          :default-active="activeMenu"
        >
          <el-menu-item index="/admin">
            管理首页
          </el-menu-item>
          <el-menu-item index="/admin/problems">
            题目管理
          </el-menu-item>
          <el-menu-item index="/admin/submissions">
            提交管理
          </el-menu-item>
        </el-menu>
      </el-aside>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin-layout {
  min-height: 100vh;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #1f2a37;
  color: #fff;
}

.brand {
  color: #fff;
  text-decoration: none;
  font-size: 18px;
  font-weight: 600;
}

.nav {
  display: flex;
  align-items: center;
  gap: 16px;
}

.nav a {
  color: #e5e7eb;
  text-decoration: none;
}

.logout {
  color: #e5e7eb;
}

.admin-aside {
  background: #fff;
  border-right: 1px solid #e5e7eb;
}

.admin-main {
  background: #f5f7fa;
}
</style>
