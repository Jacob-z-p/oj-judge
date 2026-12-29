<!--
  管理首页占位。B5 替换为入口卡片。
  @author jacobzp
-->
<template>
  <section class="placeholder">
    <h1>管理首页</h1>
    <p>管理端首页将在后续任务接入。</p>
    <router-link to="/admin/problems">
      题目管理
    </router-link>
  </section>
</template>

<style scoped>
.placeholder {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

h1 {
  margin: 0;
  font-size: 24px;
}

p {
  margin: 0;
  color: #4b5563;
}
</style>
