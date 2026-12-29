/**
 * 应用级 Pinia 状态，记录最近一次 Ping 成功时间。
 *
 * @author jacobzp
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAppStore = defineStore('app', () => {
  const lastPingTime = ref<string | null>(null)

  function setLastPingTime(time: string) {
    lastPingTime.value = time
  }

  return {
    lastPingTime,
    setLastPingTime,
  }
})
