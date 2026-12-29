/**
 * Axios 实例：附加 Bearer、业务码失败、401 单飞刷新、40301 禁用退出。
 *
 * @author jacobzp
 */
import axios, {
  type AxiosError,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { ElMessage } from 'element-plus'
import { clearTokens, getAccessToken, getRefreshToken, setTokens } from '../auth/storage'
import { ApiError, isApiResult, readResultCode } from './error'
import { preserveLongIdTransform } from './json'
import type { ApiResult, TokenPayload } from './types'

declare module 'axios' {
  export interface InternalAxiosRequestConfig {
    _retry?: boolean
  }
}

const AUTH_SKIP_REFRESH_PATHS = ['/api/auth/login', '/api/auth/register', '/api/auth/refresh']

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000,
  transformResponse: [preserveLongIdTransform],
})

/** 刷新专用实例，避免进入 401 再刷新循环。 */
const refreshClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000,
  transformResponse: [preserveLongIdTransform],
})

let refreshPromise: Promise<string> | null = null

function requestPath(config: InternalAxiosRequestConfig | undefined): string {
  const raw = config?.url ?? ''
  try {
    return new URL(raw, 'http://local.invalid').pathname
  } catch {
    return raw
  }
}

function shouldSkipRefresh(config: InternalAxiosRequestConfig | undefined): boolean {
  const path = requestPath(config)
  return AUTH_SKIP_REFRESH_PATHS.some((item) => path === item || path.endsWith(item))
}

async function syncStoreAfterRefresh(payload: TokenPayload): Promise<void> {
  const { useAuthStore } = await import('../stores/auth')
  useAuthStore().applySession(payload)
}

async function clearSessionAndRedirect(): Promise<void> {
  clearTokens()
  try {
    const { useAuthStore } = await import('../stores/auth')
    useAuthStore().clearSession()
  } catch {
    // Pinia 尚未就绪时只清本地令牌。
  }

  const router = (await import('../router')).default
  const current = router.currentRoute.value
  if (current.meta.requiresAuth && current.path !== '/login') {
    await router.replace({
      path: '/login',
      query: { redirect: current.fullPath },
    })
  }
}

async function doRefresh(): Promise<string> {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    throw new ApiError('未登录或令牌无效', 40100, 401)
  }

  const response = await refreshClient.post<ApiResult<TokenPayload>>('/api/auth/refresh', {
    refreshToken,
  })
  const result = response.data
  if (!isApiResult(result) || result.code !== 0 || !result.data) {
    const code = isApiResult(result) ? result.code : 40100
    const message = isApiResult(result) ? result.message : '刷新令牌失败'
    throw new ApiError(message || '刷新令牌失败', code, response.status)
  }

  setTokens(result.data.accessToken, result.data.refreshToken)
  await syncStoreAfterRefresh(result.data)
  return result.data.accessToken
}

/** 并发 401 共用同一次 refresh。 */
export function refreshAccessTokenSingleFlight(): Promise<string> {
  if (!refreshPromise) {
    refreshPromise = doRefresh().finally(() => {
      refreshPromise = null
    })
  }
  return refreshPromise
}

function rejectBusinessFailure(response: AxiosResponse): Promise<never> | null {
  const payload = response.data as unknown
  if (isApiResult(payload) && payload.code !== 0) {
    return Promise.reject(new ApiError(payload.message || '请求失败', payload.code, response.status))
  }
  return null
}

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getAccessToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const businessFailure = rejectBusinessFailure(response)
    if (businessFailure) {
      return businessFailure
    }
    return response
  },
  async (error: AxiosError) => {
    const status = error.response?.status
    const payload = error.response?.data
    const code = readResultCode(payload)
    const config = error.config

    if (status === 403 && code === 40301) {
      ElMessage.error('账号已禁用')
      await clearSessionAndRedirect()
      return Promise.reject(new ApiError('账号已禁用', 40301, 403))
    }

    if (status === 401 && config && !config._retry && !shouldSkipRefresh(config) && getRefreshToken()) {
      config._retry = true
      try {
        const accessToken = await refreshAccessTokenSingleFlight()
        config.headers.set('Authorization', `Bearer ${accessToken}`)
        return http(config)
      } catch (refreshError) {
        const refreshCode = refreshError instanceof ApiError
          ? refreshError.code
          : axios.isAxiosError(refreshError)
            ? readResultCode(refreshError.response?.data)
            : undefined
        if (refreshCode === 40301) {
          ElMessage.error('账号已禁用')
        }
        await clearSessionAndRedirect()
        if (refreshError instanceof ApiError) {
          return Promise.reject(refreshError)
        }
        const message =
          axios.isAxiosError(refreshError) && isApiResult(refreshError.response?.data)
            ? refreshError.response.data.message
            : '登录已失效，请重新登录'
        return Promise.reject(
          new ApiError(message || '登录已失效，请重新登录', refreshCode ?? 40100, 401),
        )
      }
    }

    if (isApiResult(payload)) {
      return Promise.reject(new ApiError(payload.message || '请求失败', payload.code, status))
    }

    return Promise.reject(error)
  },
)

export default http
