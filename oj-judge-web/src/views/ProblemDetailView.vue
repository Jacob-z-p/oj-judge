<!--
  做题页占位。B5 替换为 Markdown、样例、Monaco 与本地草稿。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const problemId = computed(() => String(route.params.id ?? ''))
</script>

<template>
  <section class="placeholder">
    <h1>题目 {{ problemId }}</h1>
    <p>做题页将在后续任务接入。当前仅注册路由。</p>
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
