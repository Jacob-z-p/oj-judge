/**
 * Ping 接口封装与响应类型。
 *
 * @author jacobzp
 */
import http from './http'
import type { ApiResult } from './types'

export type { ApiResult }

export interface PingData {
  service: string
  profile?: string
  time: string
}

export async function getPing(): Promise<ApiResult<PingData>> {
  const response = await http.get<ApiResult<PingData>>('/api/ping')
  return response.data
}
