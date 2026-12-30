/**
 * 提交状态、结论展示文案，以及耗时、内存、时间格式化。
 *
 * @author jacobzp
 */
import { LANGUAGE_LABELS, isProblemLanguage } from '../problem/constants'

export const SUBMISSION_STATUSES = ['PENDING', 'JUDGING', 'FINISHED', 'FAILED'] as const
export type SubmissionStatusCode = (typeof SUBMISSION_STATUSES)[number]

export const SUBMISSION_VERDICTS = ['AC', 'WA', 'TLE', 'MLE', 'RE', 'CE', 'OLE', 'SE'] as const
export type SubmissionVerdictCode = (typeof SUBMISSION_VERDICTS)[number]

export const CODE_MAX_BYTES = 65536

export const STATUS_LABELS: Record<SubmissionStatusCode, string> = {
  PENDING: '排队中',
  JUDGING: '判题中',
  FINISHED: '已完成',
  FAILED: '系统错误',
}

export const VERDICT_LABELS: Record<SubmissionVerdictCode, string> = {
  AC: '通过',
  WA: '答案错误',
  TLE: '超时',
  MLE: '超内存',
  OLE: '输出超限',
  RE: '运行错误',
  CE: '编译错误',
  SE: '系统错误',
}

export type VerdictTagType = 'success' | 'warning' | 'danger' | 'info' | 'primary'

export const VERDICT_TAG_TYPES: Record<string, VerdictTagType> = {
  PENDING: 'info',
  JUDGING: 'primary',
  AC: 'success',
  WA: 'danger',
  TLE: 'warning',
  MLE: 'warning',
  OLE: 'warning',
  RE: 'danger',
  CE: 'warning',
  SE: 'info',
  FAILED: 'info',
}

export function isSubmissionStatus(value: string): value is SubmissionStatusCode {
  return (SUBMISSION_STATUSES as readonly string[]).includes(value)
}

export function isSubmissionVerdict(value: string): value is SubmissionVerdictCode {
  return (SUBMISSION_VERDICTS as readonly string[]).includes(value)
}

export function isUnfinishedStatus(status: string | null | undefined): boolean {
  return status === 'PENDING' || status === 'JUDGING'
}

/** 列表与详情共用：未结束显示状态，FAILED 无结论时按 SE 展示。 */
export function displayResultKey(
  status: string | null | undefined,
  verdict: string | null | undefined,
): string {
  if (status === 'PENDING' || status === 'JUDGING') {
    return status
  }
  if (verdict) {
    return verdict
  }
  if (status === 'FAILED') {
    return 'SE'
  }
  return status ?? ''
}

export function displayResultLabel(
  status: string | null | undefined,
  verdict: string | null | undefined,
): string {
  const key = displayResultKey(status, verdict)
  if (isSubmissionVerdict(key)) {
    return VERDICT_LABELS[key]
  }
  if (isSubmissionStatus(key)) {
    return STATUS_LABELS[key]
  }
  return key || '-'
}

export function languageLabel(value: string | null | undefined): string {
  if (!value) {
    return '-'
  }
  return isProblemLanguage(value) ? LANGUAGE_LABELS[value] : value
}

export function formatTimeUsed(timeUsedMs: number | null | undefined): string {
  if (typeof timeUsedMs !== 'number' || !Number.isFinite(timeUsedMs)) {
    return '-'
  }
  return `${timeUsedMs} ms`
}

/** 不足 1024KB 显示 N KB，否则显示一位小数的 N.N MB。 */
export function formatMemoryUsed(memoryUsedKb: number | null | undefined): string {
  if (typeof memoryUsedKb !== 'number' || !Number.isFinite(memoryUsedKb)) {
    return '-'
  }
  if (memoryUsedKb < 1024) {
    return `${memoryUsedKb} KB`
  }
  return `${(memoryUsedKb / 1024).toFixed(1)} MB`
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ')
}

export function displayText(value: string | number | null | undefined): string {
  if (value === null || value === undefined || value === '') {
    return '-'
  }
  return String(value)
}

export function utf8ByteLength(value: string): number {
  return new TextEncoder().encode(value).length
}

export function queryParam(value: unknown): string {
  if (Array.isArray(value)) {
    return typeof value[0] === 'string' ? value[0] : ''
  }
  return typeof value === 'string' ? value : ''
}

export function parsePositiveInt(value: string, fallback: number): number {
  const parsed = Number.parseInt(value, 10)
  return Number.isInteger(parsed) && parsed > 0 ? parsed : fallback
}
