/**
 * 把 Axios / 业务失败统一成页面可展示的错误信息。
 *
 * @author jacobzp
 */
import axios from 'axios'
import type { ApiResult } from './types'

/** 业务码失败或 HTTP 失败。 */
export class ApiError extends Error {
  readonly code: number
  readonly httpStatus?: number

  constructor(message: string, code: number, httpStatus?: number) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.httpStatus = httpStatus
  }
}

export function isApiResult(value: unknown): value is ApiResult<unknown> {
  if (!value || typeof value !== 'object') {
    return false
  }
  const payload = value as { code?: unknown; message?: unknown }
  return typeof payload.code === 'number' && typeof payload.message === 'string'
}

export function readResultCode(value: unknown): number | undefined {
  if (!isApiResult(value)) {
    return undefined
  }
  return value.code
}

export function resolveErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message
  }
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
