/**
 * 提交详情轮询：未结束时串行请求，终态、超时、连续失败或离开页面时停止。
 *
 * @author jacobzp
 */
import axios from 'axios'
import { onBeforeUnmount, ref, watch, type Ref } from 'vue'
import { ApiError, resolveErrorMessage } from '../api/error'
import { fetchSubmissionDetail, type SubmissionDetail } from '../api/submission'
import { isUnfinishedStatus } from './constants'

const POLL_INTERVAL_MS = 1500
const POLL_TIMEOUT_MS = 60_000
const MAX_TRANSIENT_FAILURES = 3

function isNotFoundError(error: unknown): boolean {
  if (error instanceof ApiError) {
    return error.code === 40400 || error.httpStatus === 404
  }
  return axios.isAxiosError(error) && error.response?.status === 404
}

function isTransientError(error: unknown): boolean {
  if (error instanceof ApiError) {
    return (error.httpStatus ?? 0) >= 500
  }
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return true
    }
    return error.response.status >= 500
  }
  return false
}

export function useSubmissionPolling(submissionId: Ref<string>) {
  const detail = ref<SubmissionDetail | null>(null)
  const loading = ref(false)
  const loadError = ref('')
  const notFound = ref(false)
  const timedOut = ref(false)
  const canRetry = ref(false)
  const polling = ref(false)

  let timer: number | null = null
  let generation = 0
  let startedAt = 0
  let consecutiveFailures = 0

  function clearTimer() {
    if (timer !== null) {
      window.clearTimeout(timer)
      timer = null
    }
  }

  function stopPolling() {
    polling.value = false
    clearTimer()
  }

  function scheduleNext(current: number) {
    clearTimer()
    timer = window.setTimeout(() => {
      void pollOnce(current, false)
    }, POLL_INTERVAL_MS)
  }

  async function pollOnce(current: number, initial: boolean) {
    if (current !== generation) {
      return
    }
    if (initial) {
      loading.value = true
    }
    try {
      const result = await fetchSubmissionDetail(submissionId.value)
      if (current !== generation) {
        return
      }
      consecutiveFailures = 0
      detail.value = result
      loadError.value = ''
      notFound.value = false
      canRetry.value = false
      if (!isUnfinishedStatus(result.status)) {
        stopPolling()
        timedOut.value = false
        return
      }
      if (Date.now() - startedAt >= POLL_TIMEOUT_MS) {
        stopPolling()
        timedOut.value = true
        canRetry.value = true
        return
      }
      polling.value = true
      scheduleNext(current)
    } catch (error) {
      if (current !== generation) {
        return
      }
      if (isNotFoundError(error)) {
        detail.value = null
        notFound.value = true
        loadError.value = resolveErrorMessage(error)
        canRetry.value = false
        stopPolling()
        return
      }
      if (isTransientError(error)) {
        consecutiveFailures += 1
        if (consecutiveFailures >= MAX_TRANSIENT_FAILURES) {
          loadError.value = resolveErrorMessage(error)
          canRetry.value = true
          stopPolling()
          return
        }
        polling.value = true
        scheduleNext(current)
        return
      }
      loadError.value = resolveErrorMessage(error)
      canRetry.value = true
      stopPolling()
    } finally {
      if (current === generation) {
        loading.value = false
      }
    }
  }

  function start() {
    generation += 1
    const current = generation
    clearTimer()
    startedAt = Date.now()
    consecutiveFailures = 0
    timedOut.value = false
    canRetry.value = false
    notFound.value = false
    loadError.value = ''
    polling.value = true
    void pollOnce(current, true)
  }

  function refresh() {
    start()
  }

  watch(
    submissionId,
    (id) => {
      detail.value = null
      if (!id) {
        stopPolling()
        notFound.value = true
        loadError.value = '提交不存在'
        return
      }
      start()
    },
    { immediate: true },
  )

  onBeforeUnmount(() => {
    generation += 1
    stopPolling()
  })

  return {
    detail,
    loading,
    loadError,
    notFound,
    timedOut,
    canRetry,
    polling,
    refresh,
  }
}
