<!--
  管理端题目创建 / 编辑占位。B5 替换为题面、用例与发布操作。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const isCreate = computed(() => route.name === 'admin-problem-new')
const problemId = computed(() => String(route.params.id ?? ''))
</script>

<template>
  <section class="placeholder">
    <h1>{{ isCreate ? '创建题目' : `编辑题目 ${problemId}` }}</h1>
    <p>管理端编辑页将在后续任务接入。</p>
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
