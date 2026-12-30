<!--
  提交状态与结论标签。未结束显示排队中 / 判题中，FAILED 无结论时按系统错误展示。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import {
  VERDICT_TAG_TYPES,
  displayResultKey,
  displayResultLabel,
} from '../submission/constants'

const props = defineProps<{
  status?: string | null
  verdict?: string | null
}>()

const label = computed(() => displayResultLabel(props.status, props.verdict))
const tagType = computed(() => VERDICT_TAG_TYPES[displayResultKey(props.status, props.verdict)] ?? 'info')
</script>

<template>
  <el-tag
    :type="tagType"
    size="small"
  >
    {{ label }}
  </el-tag>
</template>
