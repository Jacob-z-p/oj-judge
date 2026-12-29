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
