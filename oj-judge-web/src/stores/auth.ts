/**
 * 登录态：令牌、当前用户、恢复会话、登录与退出。
 *
 * @author jacobzp
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchCurrentUser, login as loginRequest, logout as logoutRequest } from '../api/auth'
import type { LoginRequest } from '../api/auth'
import type { AuthUser, TokenPayload } from '../api/types'
import { clearTokens, getAccessToken, getRefreshToken, setTokens } from '../auth/storage'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref<string | null>(getAccessToken())
  const refreshToken = ref<string | null>(getRefreshToken())
  const user = ref<AuthUser | null>(null)
  const restored = ref(false)

  let restorePromise: Promise<void> | null = null

  const isLoggedIn = computed(() => Boolean(accessToken.value && user.value))
  const isAdmin = computed(() => user.value?.role === 'admin')

  function applySession(payload: TokenPayload): void {
    accessToken.value = payload.accessToken
    refreshToken.value = payload.refreshToken
    user.value = payload.user
    setTokens(payload.accessToken, payload.refreshToken)
  }

  function setUser(next: AuthUser): void {
    user.value = next
  }

  function clearSession(): void {
    accessToken.value = null
    refreshToken.value = null
    user.value = null
    clearTokens()
  }

  async function restore(): Promise<void> {
    if (restored.value) {
      return
    }
    if (restorePromise) {
      return restorePromise
    }

    restorePromise = (async () => {
      accessToken.value = getAccessToken()
      refreshToken.value = getRefreshToken()
      if (!accessToken.value) {
        user.value = null
        return
      }
      try {
        user.value = await fetchCurrentUser()
        accessToken.value = getAccessToken()
        refreshToken.value = getRefreshToken()
      } catch {
        clearSession()
      }
    })().finally(() => {
      restored.value = true
      restorePromise = null
    })

    return restorePromise
  }

  async function login(payload: LoginRequest): Promise<void> {
    const result = await loginRequest(payload)
    applySession(result)
  }

  async function logout(): Promise<void> {
    const currentRefresh = refreshToken.value ?? getRefreshToken()
    try {
      if (currentRefresh && accessToken.value) {
        await logoutRequest(currentRefresh)
      }
    } catch {
      // 退出接口失败仍清理本地登录态，保证前端可退出。
    } finally {
      clearSession()
    }
  }

  return {
    accessToken,
    refreshToken,
    user,
    restored,
    isLoggedIn,
    isAdmin,
    applySession,
    setUser,
    clearSession,
    restore,
    login,
    logout,
  }
})
