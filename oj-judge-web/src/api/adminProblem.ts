/**
 * 管理端题目接口：分页、详情、创建更新、用例覆盖、发布下架与删除。
 *
 * @author jacobzp
 */
import http from './http'
import { preserveLongIdTransform } from './json'
import type { ApiResult, PageResult } from './types'
import type { ProblemDifficulty, ProblemLanguage, ProblemStatus } from '../problem/constants'

const longIdConfig = {
  transformResponse: [preserveLongIdTransform],
}

export interface AdminProblemListQuery {
  page?: number
  pageSize?: number
  keyword?: string
  difficulty?: ProblemDifficulty | ''
  status?: ProblemStatus | ''
}

export interface AdminProblemListItem {
  id: number | string
  title: string
  difficulty: ProblemDifficulty | string
  tags: string[]
  status: ProblemStatus | string
  acceptRate?: number
  submitCount?: number
  acceptCount?: number
  updatedAt?: string
}

export interface AdminProblemCase {
  id?: number | string
  seq: number
  inputData: string
  outputData: string
  sample: boolean
  score: number
}

export interface AdminProblemDetail {
  id: number | string
  title: string
  slug?: string | null
  difficulty: ProblemDifficulty | string
  tags: string[]
  statementMd: string
  inputDesc: string
  outputDesc: string
  samples?: Array<{ seq: number; input: string; output: string }>
  answerMd?: string | null
  timeLimitMs: number
  memoryLimitKb: number
  languages: Array<ProblemLanguage | string>
  status: ProblemStatus | string
  createdBy?: number | string
  createdAt?: string
  updatedAt?: string
  cases: AdminProblemCase[]
}

export interface AdminProblemWriteRequest {
  title: string
  slug?: string | null
  difficulty: ProblemDifficulty | string
  tags: string[]
  statementMd: string
  inputDesc: string
  outputDesc: string
  answerMd?: string | null
  timeLimitMs: number
  memoryLimitKb: number
  languages: Array<ProblemLanguage | string>
}

export interface AdminProblemCreateResult {
  id: number | string
}

export async function fetchAdminProblemList(
  query: AdminProblemListQuery,
): Promise<PageResult<AdminProblemListItem>> {
  const response = await http.get<ApiResult<PageResult<AdminProblemListItem>>>('/api/admin/problems', {
    ...longIdConfig,
    params: {
      page: query.page ?? 1,
      pageSize: query.pageSize ?? 20,
      keyword: query.keyword || undefined,
      difficulty: query.difficulty || undefined,
      status: query.status || undefined,
    },
  })
  return response.data.data
}

export async function fetchAdminProblemDetail(id: string): Promise<AdminProblemDetail> {
  const response = await http.get<ApiResult<AdminProblemDetail>>(
    `/api/admin/problems/${id}`,
    longIdConfig,
  )
  return response.data.data
}

export async function createAdminProblem(
  payload: AdminProblemWriteRequest,
): Promise<AdminProblemCreateResult> {
  const response = await http.post<ApiResult<AdminProblemCreateResult>>(
    '/api/admin/problems',
    payload,
    longIdConfig,
  )
  return response.data.data
}

export async function updateAdminProblem(
  id: string,
  payload: AdminProblemWriteRequest,
): Promise<void> {
  await http.put<ApiResult<unknown>>(`/api/admin/problems/${id}`, payload)
}

export async function replaceAdminProblemCases(
  id: string,
  cases: AdminProblemCase[],
): Promise<void> {
  await http.put<ApiResult<unknown>>(`/api/admin/problems/${id}/cases`, { cases })
}

export async function publishAdminProblem(id: string): Promise<void> {
  await http.post<ApiResult<unknown>>(`/api/admin/problems/${id}/publish`)
}

export async function archiveAdminProblem(id: string): Promise<void> {
  await http.post<ApiResult<unknown>>(`/api/admin/problems/${id}/archive`)
}

export async function deleteAdminProblem(id: string): Promise<void> {
  await http.delete<ApiResult<unknown>>(`/api/admin/problems/${id}`)
}
