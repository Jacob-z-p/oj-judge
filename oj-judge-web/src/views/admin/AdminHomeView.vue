<!--
  管理首页：入口卡片，链到题目管理与提交管理。
  @author jacobzp
-->
<template>
  <section class="admin-home">
    <h1>管理首页</h1>
    <p>管理员可在此维护题目、用例、发布状态，并查看全站提交。</p>
    <div class="cards">
      <router-link
        class="card"
        to="/admin/problems"
      >
        <h2>题目管理</h2>
        <p>创建、编辑、发布、下架和删除题目，维护判题用例。</p>
      </router-link>
      <router-link
        class="card"
        to="/admin/submissions"
      >
        <h2>提交管理</h2>
        <p>按用户、题目和结论筛选全站提交，并查看失败用例。</p>
      </router-link>
    </div>
  </section>
</template>

<style scoped>
.admin-home {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

h1 {
  margin: 0;
  font-size: 24px;
}

.admin-home > p {
  margin: 0;
  color: #4b5563;
}

.cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
  margin-top: 8px;
}

.card {
  display: block;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
  text-decoration: none;
  color: inherit;
  box-shadow: 0 1px 2px rgb(15 23 42 / 8%);
}

.card h2 {
  margin: 0 0 8px;
  font-size: 18px;
}

.card p {
  margin: 0;
  color: #4b5563;
}
</style>
