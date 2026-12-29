<!--
  无权限页：已登录但角色不足时进入。
  @author jacobzp
-->
<template>
  <section class="forbidden">
    <h1>无权限</h1>
    <p>当前账号不能访问该页面。</p>
    <router-link to="/problems">
      返回题目列表
    </router-link>
  </section>
</template>

<style scoped>
.forbidden {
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
