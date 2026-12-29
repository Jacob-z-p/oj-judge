/**
 * 用户资料接口：公开资料、修改资料、修改密码。
 *
 * @author jacobzp
 */
import http from './http'
import type { ApiResult, AuthUser, PublicProfile } from './types'

export interface UpdateProfileRequest {
  nickname?: string
  bio?: string
}

export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
}

export async function fetchPublicProfile(id: number): Promise<PublicProfile> {
  const response = await http.get<ApiResult<PublicProfile>>(`/api/users/${id}/profile`)
  return response.data.data
}

export async function updateMyProfile(payload: UpdateProfileRequest): Promise<AuthUser> {
  const response = await http.patch<ApiResult<AuthUser>>('/api/users/me', payload)
  return response.data.data
}

export async function changeMyPassword(payload: ChangePasswordRequest): Promise<void> {
  await http.post<ApiResult<unknown>>('/api/users/me/password', payload)
}
