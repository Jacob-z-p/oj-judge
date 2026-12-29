/**
 * 前端统一响应与账号相关类型，字段与 P1 接口契约对齐。
 *
 * @author jacobzp
 */

/** 统一响应信封。成功时 code=0 且 message=ok。 */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

/** 分页结果。页码从 1 起。 */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

export type UserRole = 'user' | 'admin'

export type UserStatus = 'active' | 'banned'

/** 登录态中的当前用户。不含密码哈希。雪花 ID 按字符串保存。 */
export interface AuthUser {
  id: string
  username: string
  nickname: string
  bio?: string
  role: UserRole
  status?: UserStatus
  solvedCount?: number
  submitCount?: number
}

/** 登录 / 刷新成功 data。 */
export interface TokenPayload {
  accessToken: string
  refreshToken: string
  expiresIn: number
  user: AuthUser
}

/** 注册成功 data。注册后不自动登录。 */
export interface RegisterResult {
  id: string
  username: string
  nickname: string
  role: UserRole
}

/** 公开资料。不含 role、status。 */
export interface PublicProfile {
  id: string
  username: string
  nickname: string
  bio: string
  solvedCount: number
  submitCount: number
}
