<!--
  题面 Markdown 展示。html: false，原始 HTML 按文本转义。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { renderMarkdown } from '../problem/markdown'
import 'highlight.js/styles/github.css'

const props = defineProps<{
  source: string
}>()

const html = computed(() => renderMarkdown(props.source))
</script>

<template>
  <!-- 受控容器插入渲染结果；markdown-it 已关闭 HTML。 -->
  <!-- eslint-disable vue/no-v-html -->
  <div
    class="markdown-view"
    v-html="html"
  />
  <!-- eslint-enable vue/no-v-html -->
</template>

<style scoped>
.markdown-view {
  line-height: 1.7;
  color: #1f2937;
  word-break: break-word;
}

.markdown-view :deep(h1),
.markdown-view :deep(h2),
.markdown-view :deep(h3) {
  margin: 1em 0 0.5em;
  line-height: 1.3;
}

.markdown-view :deep(p),
.markdown-view :deep(ul),
.markdown-view :deep(ol),
.markdown-view :deep(pre),
.markdown-view :deep(blockquote) {
  margin: 0.6em 0;
}

.markdown-view :deep(pre) {
  padding: 12px;
  overflow: auto;
  background: #f6f8fa;
  border-radius: 6px;
}

.markdown-view :deep(code) {
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 0.92em;
}

.markdown-view :deep(:not(pre) > code) {
  padding: 0.1em 0.35em;
  background: #f3f4f6;
  border-radius: 4px;
}

.markdown-view :deep(a) {
  color: #2563eb;
}

.markdown-view :deep(table) {
  border-collapse: collapse;
}

.markdown-view :deep(th),
.markdown-view :deep(td) {
  padding: 6px 10px;
  border: 1px solid #e5e7eb;
}
</style>
