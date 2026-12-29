/**
 * 题目难度、状态、语言与做题草稿约定。
 *
 * @author jacobzp
 */

export const PROBLEM_DIFFICULTIES = ['easy', 'medium', 'hard'] as const
export type ProblemDifficulty = (typeof PROBLEM_DIFFICULTIES)[number]

export const PROBLEM_STATUSES = ['draft', 'published', 'archived'] as const
export type ProblemStatus = (typeof PROBLEM_STATUSES)[number]

export const PROBLEM_LANGUAGES = ['cpp', 'java', 'python', 'go'] as const
export type ProblemLanguage = (typeof PROBLEM_LANGUAGES)[number]

export const DIFFICULTY_LABELS: Record<ProblemDifficulty, string> = {
  easy: '简单',
  medium: '中等',
  hard: '困难',
}

export const STATUS_LABELS: Record<ProblemStatus, string> = {
  draft: '草稿',
  published: '已发布',
  archived: '已下架',
}

export const LANGUAGE_LABELS: Record<ProblemLanguage, string> = {
  cpp: 'C++',
  java: 'Java',
  python: 'Python',
  go: 'Go',
}

/** Monaco 语言 ID 与业务语言一致。 */
export const MONACO_LANGUAGE_IDS: Record<ProblemLanguage, string> = {
  cpp: 'cpp',
  java: 'java',
  python: 'python',
  go: 'go',
}

export const DEFAULT_TIME_LIMIT_MS = 1000
export const DEFAULT_MEMORY_LIMIT_KB = 262144
export const DEFAULT_LANGUAGES: ProblemLanguage[] = ['cpp', 'java', 'python', 'go']

export const LANGUAGE_TEMPLATES: Record<ProblemLanguage, string> = {
  cpp: '#include <iostream>\nint main() {\n  return 0;\n}\n',
  java: 'public class Main {\n  public static void main(String[] args) {\n  }\n}\n',
  python: '# write your code here\n',
  go: 'package main\n\nfunc main() {\n}\n',
}

export function isProblemLanguage(value: string): value is ProblemLanguage {
  return (PROBLEM_LANGUAGES as readonly string[]).includes(value)
}

export function isProblemDifficulty(value: string): value is ProblemDifficulty {
  return (PROBLEM_DIFFICULTIES as readonly string[]).includes(value)
}

export function isProblemStatus(value: string): value is ProblemStatus {
  return (PROBLEM_STATUSES as readonly string[]).includes(value)
}

export function draftStorageKey(problemId: string, language: string): string {
  return `oj.draft.${problemId}.${language}`
}

export function languageTemplate(language: string): string {
  if (isProblemLanguage(language)) {
    return LANGUAGE_TEMPLATES[language]
  }
  return ''
}

/** P1 通过率固定为 0，页面按百分比展示。 */
export function formatAcceptRate(rate: number | null | undefined): string {
  const value = typeof rate === 'number' && Number.isFinite(rate) ? rate : 0
  const percent = value > 0 && value <= 1 ? value * 100 : value
  return `${percent}%`
}

export function formatMemoryLimit(memoryLimitKb: number): string {
  if (memoryLimitKb >= 1024 && memoryLimitKb % 1024 === 0) {
    return `${memoryLimitKb / 1024} MB`
  }
  return `${memoryLimitKb} KB`
}
