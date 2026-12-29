/**
 * Ping 接口封装与响应类型。
 *
 * @author jacobzp
 */
import http from './http'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PingData {
  service: string
  profile?: string
  time: string
}

export async function getPing(): Promise<ApiResult<PingData>> {
  const response = await http.get<ApiResult<PingData>>('/api/ping')
  return response.data
}
