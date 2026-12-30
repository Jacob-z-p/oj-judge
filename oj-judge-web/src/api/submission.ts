/**
 * 提交接口：创建、本人列表、详情与管理端全站列表。筛选参数为空时不发送。
 *
 * @author jacobzp
 */
import http from './http'
import type { ApiResult, PageResult } from './types'

export type SubmissionStatus = 'PENDING' | 'JUDGING' | 'FINISHED' | 'FAILED'

export type SubmissionVerdict = 'AC' | 'WA' | 'TLE' | 'MLE' | 'RE' | 'CE' | 'OLE' | 'SE'

export type SubmissionAccess = 'PUBLIC' | 'OWNER' | 'ADMIN'

export interface SubmissionCreateRequest {
  problemId: string
  language: string
  code: string
}

export interface SubmissionCreateResult {
  submissionId: string
  status: SubmissionStatus | string
}

export interface SubmissionListQuery {
  page?: number
  pageSize?: number
  problemId?: string
  status?: string
  language?: string
  verdict?: string
}

export interface SubmissionListItem {
  id: string
  problemId: string
  problemTitle: string | null
  language: string
  status: SubmissionStatus | string
  verdict: SubmissionVerdict | string | null
  timeUsedMs: number | null
  memoryUsedKb: number | null
  createdAt: string | null
}

export interface AdminSubmissionListQuery extends SubmissionListQuery {
  userId?: string
  username?: string
}

export interface AdminSubmissionListItem extends SubmissionListItem {
  userId: string
  username: string | null
  nickname: string | null
  failedCaseSeq: number | null
  retryCount: number | null
  judgedAt: string | null
}

export interface JudgeCaseInfo {
  seq: number
  verdict: SubmissionVerdict | string
  timeUsedMs: number
  memoryUsedKb: number
}

export interface JudgeInfo {
  timeLimitMs: number | null
  memoryLimitKb: number | null
  totalCases: number | null
  compileMessage: string | null
  cases: JudgeCaseInfo[]
}

/** 详情。受控字段不可见时从 JSON 省略，因此用可选属性。 */
export interface SubmissionDetail {
  id: string
  problemId: string
  problemTitle: string | null
  userId: string
  nickname: string | null
  language: string
  status: SubmissionStatus | string
  verdict: SubmissionVerdict | string | null
  timeUsedMs: number | null
  memoryUsedKb: number | null
  createdAt: string | null
  judgedAt: string | null
  access: SubmissionAccess | string
  code?: string
  message?: string
  compileMessage?: string
  failedCaseSeq?: number
  retryCount?: number
  judgeInfo?: JudgeInfo
}

function omitEmpty(value: string | undefined): string | undefined {
  const trimmed = value?.trim()
  return trimmed ? trimmed : undefined
}

function listParams(query: SubmissionListQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {
    page: query.page ?? 1,
    pageSize: query.pageSize ?? 20,
  }
  const problemId = omitEmpty(query.problemId)
  const status = omitEmpty(query.status)
  const language = omitEmpty(query.language)
  const verdict = omitEmpty(query.verdict)
  if (problemId) {
    params.problemId = problemId
  }
  if (status) {
    params.status = status
  }
  if (language) {
    params.language = language
  }
  if (verdict) {
    params.verdict = verdict
  }
  return params
}

export async function createSubmission(
  payload: SubmissionCreateRequest,
): Promise<SubmissionCreateResult> {
  const response = await http.post<ApiResult<SubmissionCreateResult>>('/api/submissions', payload)
  return response.data.data
}

export async function fetchMySubmissions(
  query: SubmissionListQuery,
): Promise<PageResult<SubmissionListItem>> {
  const response = await http.get<ApiResult<PageResult<SubmissionListItem>>>('/api/submissions', {
    params: listParams(query),
  })
  return response.data.data
}

export async function fetchSubmissionDetail(id: string): Promise<SubmissionDetail> {
  const response = await http.get<ApiResult<SubmissionDetail>>(`/api/submissions/${id}`)
  return response.data.data
}

export async function fetchAdminSubmissions(
  query: AdminSubmissionListQuery,
): Promise<PageResult<AdminSubmissionListItem>> {
  const params = listParams(query)
  const userId = omitEmpty(query.userId)
  const username = omitEmpty(query.username)
  if (userId) {
    params.userId = userId
  }
  if (username) {
    params.username = username
  }
  const response = await http.get<ApiResult<PageResult<AdminSubmissionListItem>>>(
    '/api/admin/submissions',
    { params },
  )
  return response.data.data
}
