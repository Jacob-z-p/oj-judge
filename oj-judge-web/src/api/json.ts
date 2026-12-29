/**
 * 解析接口 JSON。把 16 位及以上的整数先收成字符串，避免雪花 ID 超出 JS 安全整数。
 * 由 http.ts 作为默认 transformResponse 使用，不改拦截器与 401 单飞刷新。
 *
 * @author jacobzp
 */
import type { AxiosResponseTransformer } from 'axios'

export function parseJsonPreserveLongIds(raw: string): unknown {
  // 仅处理对象字段中的超长整数，例如 "id": 1234567890123456789
  return JSON.parse(raw.replace(/:\s*(-?\d{16,})/g, ': "$1"'))
}

export const preserveLongIdTransform: AxiosResponseTransformer = (data) => {
  if (typeof data !== 'string' || data.length === 0) {
    return data
  }
  try {
    return parseJsonPreserveLongIds(data)
  } catch {
    return data
  }
}
