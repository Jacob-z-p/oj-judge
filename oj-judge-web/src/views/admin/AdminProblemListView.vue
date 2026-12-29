<!--
  管理端题目列表占位。B5 替换为状态筛选与管理操作。
  @author jacobzp
-->
<template>
  <section class="placeholder">
    <h1>题目管理</h1>
    <p>管理端题目列表将在后续任务接入。</p>
    <router-link to="/admin/problems/new">
      创建题目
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
