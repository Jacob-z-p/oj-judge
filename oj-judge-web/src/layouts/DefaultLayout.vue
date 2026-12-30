<!--
  默认布局：顶栏导航与主内容区。做题页与提交页取消 960px 窄栏。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const wide = computed(
  () =>
    route.name === 'problem-detail' ||
    route.name === 'submission-list' ||
    route.name === 'submission-detail',
)

async function onLogout() {
  await auth.logout()
  if (route.meta.requiresAuth) {
    await router.push('/problems')
  }
}
</script>

<template>
  <el-container class="layout">
    <el-header class="layout-header">
      <router-link
        class="brand"
        to="/problems"
      >
        oj-judge
      </router-link>
      <nav class="nav">
        <router-link to="/problems">
          题目
        </router-link>
        <template v-if="auth.isLoggedIn">
          <router-link to="/submissions">
            提交记录
          </router-link>
          <router-link to="/profile">
            个人中心
          </router-link>
          <router-link
            v-if="auth.isAdmin"
            to="/admin"
          >
            管理
          </router-link>
          <span class="nickname">{{ auth.user?.nickname }}</span>
          <el-button
            link
            class="logout"
            @click="onLogout"
          >
            退出
          </el-button>
        </template>
        <template v-else>
          <router-link to="/login">
            登录
          </router-link>
          <router-link to="/register">
            注册
          </router-link>
        </template>
      </nav>
    </el-header>
    <el-main
      class="layout-main"
      :class="{ 'layout-main--wide': wide }"
    >
      <router-view />
    </el-main>
  </el-container>
</template>

<style scoped>
.layout {
  min-height: 100vh;
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  background: #1f2a37;
  color: #fff;
}

.brand {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: #fff;
  text-decoration: none;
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

.nav a.router-link-active {
  color: #fff;
  font-weight: 600;
}

.nickname {
  color: #fff;
}

.logout {
  color: #e5e7eb;
}

.layout-main {
  max-width: 960px;
  width: 100%;
  margin: 0 auto;
}

.layout-main--wide {
  max-width: none;
}
</style>
