/**
 * 公开题目接口：分页列表与公开详情。
 *
 * @author jacobzp
 */
import http from './http'
import { preserveLongIdTransform } from './json'
import type { ApiResult, PageResult } from './types'
import type { ProblemDifficulty, ProblemLanguage } from '../problem/constants'

const longIdConfig = {
  transformResponse: [preserveLongIdTransform],
}

export interface ProblemListQuery {
  page?: number
  pageSize?: number
  keyword?: string
  tag?: string
  difficulty?: ProblemDifficulty | ''
}

export interface ProblemListItem {
  id: number | string
  title: string
  difficulty: ProblemDifficulty | string
  tags: string[]
  acceptRate: number
  submitCount: number
  acceptCount: number
}

export interface ProblemSample {
  seq: number
  input: string
  output: string
}

export interface ProblemPublicDetail {
  id: number | string
  title: string
  slug?: string | null
  difficulty: ProblemDifficulty | string
  tags: string[]
  statementMd: string
  inputDesc: string
  outputDesc: string
  samples: ProblemSample[]
  timeLimitMs: number
  memoryLimitKb: number
  languages: Array<ProblemLanguage | string>
  acceptRate: number
  submitCount: number
  acceptCount: number
}

export async function fetchProblemList(
  query: ProblemListQuery,
): Promise<PageResult<ProblemListItem>> {
  const response = await http.get<ApiResult<PageResult<ProblemListItem>>>('/api/problems', {
    ...longIdConfig,
    params: {
      page: query.page ?? 1,
      pageSize: query.pageSize ?? 20,
      keyword: query.keyword || undefined,
      tag: query.tag || undefined,
      difficulty: query.difficulty || undefined,
    },
  })
  return response.data.data
}

export async function fetchProblemDetail(id: string): Promise<ProblemPublicDetail> {
  const response = await http.get<ApiResult<ProblemPublicDetail>>(`/api/problems/${id}`, longIdConfig)
  return response.data.data
}
