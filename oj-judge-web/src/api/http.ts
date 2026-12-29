/**
 * Axios 实例。P0 默认 baseURL 为空，请求走相对路径 /api，由 Vite 代理转发。
 *
 * @author jacobzp
 */
import axios from 'axios'

// P0 默认 baseURL 为空，请求走相对路径 /api，由 Vite 代理转发。
const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000,
})

export default http
