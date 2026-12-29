<!--
  默认布局：顶栏品牌名与主内容区。
  @author jacobzp
-->
<template>
  <el-container class="layout">
    <el-header class="layout-header">
      <span class="brand">oj-judge</span>
    </el-header>
    <el-main class="layout-main">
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
  background: #1f2a37;
  color: #fff;
}

.brand {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 0.04em;
}

.layout-main {
  max-width: 960px;
  width: 100%;
  margin: 0 auto;
}
</style>
