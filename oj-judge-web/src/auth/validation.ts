/**
 * 账号表单校验规则，与 P1 后端第 5.4 节保持一致。
 *
 * @author jacobzp
 */

export const USERNAME_PATTERN = /^[A-Za-z0-9_]{4,32}$/

export const USERNAME_RULE_MESSAGE = '用户名须为 4 到 32 位字母、数字或下划线'

export const PASSWORD_RULE_MESSAGE = '密码长度须为 8 到 32 位'

export const NICKNAME_RULE_MESSAGE = '昵称长度须为 1 到 32 位'

export const BIO_RULE_MESSAGE = '简介最长 256 位'

export function isValidUsername(value: string): boolean {
  return USERNAME_PATTERN.test(value)
}

export function isValidPassword(value: string): boolean {
  return value.length >= 8 && value.length <= 32
}

export function isValidNickname(value: string): boolean {
  return value.length >= 1 && value.length <= 32
}

export function isValidBio(value: string): boolean {
  return value.length <= 256
}
