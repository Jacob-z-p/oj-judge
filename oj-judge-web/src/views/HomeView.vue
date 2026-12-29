<!--
  首页探测：进入后请求 GET /api/ping 并展示结果。
  @author jacobzp
-->
<script setup lang="ts">
import axios from 'axios'
import { onMounted, ref } from 'vue'
import { getPing, type PingData } from '../api/ping'
import { useAppStore } from '../stores/app'

const appStore = useAppStore()
const loading = ref(true)
const ping = ref<PingData | null>(null)
const errorMessage = ref('')

function resolveErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const payload = error.response?.data as { message?: string } | string | undefined
    if (typeof payload === 'string' && payload.trim()) {
      return payload.trim()
    }
    if (payload && typeof payload === 'object' && payload.message) {
      return payload.message
    }
    if (error.response) {
      return `请求失败（HTTP ${error.response.status}）`
    }
    if (error.code === 'ERR_NETWORK') {
      return '无法连接 API，请确认后端已在 8080 启动'
    }
    return error.message || '网络错误'
  }
  if (error instanceof Error) {
    return error.message
  }
  return '未知错误'
}

async function loadPing() {
  loading.value = true
  ping.value = null
  errorMessage.value = ''
  try {
    const result = await getPing()
    if (result.code !== 0 || !result.data) {
      errorMessage.value = result.message || 'Ping 返回失败'
      return
    }
    ping.value = result.data
    appStore.setLastPingTime(result.data.time)
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadPing()
})
</script>

<template>
  <section class="home">
    <h1>工程骨架探测</h1>
    <p class="hint">
      进入首页后自动请求 <code>GET /api/ping</code>。
    </p>

    <el-skeleton
      v-if="loading"
      animated
      :rows="3"
    />

    <el-alert
      v-else-if="ping"
      type="success"
      :closable="false"
      show-icon
      title="Ping 成功"
    >
      <p>service: {{ ping.service }}</p>
      <p>time: {{ ping.time }}</p>
      <p v-if="appStore.lastPingTime">
        上次记录时间: {{ appStore.lastPingTime }}
      </p>
    </el-alert>

    <el-alert
      v-else
      type="error"
      :closable="false"
      show-icon
      title="Ping 失败"
      :description="errorMessage"
    />

    <el-button
      class="retry"
      type="primary"
      :loading="loading"
      @click="loadPing"
    >
      重新探测
    </el-button>
  </section>
</template>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

h1 {
  margin: 0;
  font-size: 24px;
}

.hint {
  margin: 0;
  color: #4b5563;
}

.retry {
  align-self: flex-start;
}
</style>
