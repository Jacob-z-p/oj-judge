/**
 * 认证接口：注册、登录、刷新、退出、当前用户。
 *
 * @author jacobzp
 */
import http from './http'
import type { ApiResult, AuthUser, RegisterResult, TokenPayload } from './types'

export interface RegisterRequest {
  username: string
  password: string
  nickname?: string
}

export interface LoginRequest {
  username: string
  password: string
}

export async function register(payload: RegisterRequest): Promise<RegisterResult> {
  const response = await http.post<ApiResult<RegisterResult>>('/api/auth/register', payload)
  return response.data.data
}

export async function login(payload: LoginRequest): Promise<TokenPayload> {
  const response = await http.post<ApiResult<TokenPayload>>('/api/auth/login', payload)
  return response.data.data
}

export async function refresh(refreshToken: string): Promise<TokenPayload> {
  const response = await http.post<ApiResult<TokenPayload>>('/api/auth/refresh', { refreshToken })
  return response.data.data
}

export async function logout(refreshToken: string): Promise<void> {
  await http.post<ApiResult<unknown>>('/api/auth/logout', { refreshToken })
}

export async function fetchCurrentUser(): Promise<AuthUser> {
  const response = await http.get<ApiResult<AuthUser>>('/api/auth/me')
  return response.data.data
}
