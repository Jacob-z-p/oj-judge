<!--
  管理端全站提交：在本人列表基础上增加用户名筛选、用户列和失败用例列。
  @author jacobzp
-->
<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchAdminSubmissions, type AdminSubmissionListItem } from '../../api/submission'
import { resolveErrorMessage } from '../../api/error'
import VerdictTag from '../../components/VerdictTag.vue'
import { PROBLEM_LANGUAGES, LANGUAGE_LABELS } from '../../problem/constants'
import {
  SUBMISSION_STATUSES,
  SUBMISSION_VERDICTS,
  STATUS_LABELS,
  VERDICT_LABELS,
  displayText,
  formatDateTime,
  formatMemoryUsed,
  formatTimeUsed,
  isSubmissionStatus,
  isSubmissionVerdict,
  isUnfinishedStatus,
  languageLabel,
  parsePositiveInt,
  queryParam,
} from '../../submission/constants'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const items = ref<AdminSubmissionListItem[]>([])
const total = ref(0)

const filters = reactive({
  username: '',
  problemId: '',
  status: '',
  language: '',
  verdict: '',
  page: 1,
  pageSize: 20,
})

const applied = reactive({
  username: '',
  problemId: '',
  status: '',
  language: '',
  verdict: '',
  page: 1,
  pageSize: 20,
})

let refreshTimer: number | null = null
let requestSeq = 0
let applyingQuery = false

const hasUnfinished = computed(() => items.value.some((item) => isUnfinishedStatus(item.status)))

function readQuery() {
  filters.username = queryParam(route.query.username)
  filters.problemId = queryParam(route.query.problemId)
  const status = queryParam(route.query.status)
  filters.status = isSubmissionStatus(status) ? status : ''
  const language = queryParam(route.query.language)
  filters.language = (PROBLEM_LANGUAGES as readonly string[]).includes(language) ? language : ''
  const verdict = queryParam(route.query.verdict)
  filters.verdict = isSubmissionVerdict(verdict) ? verdict : ''
  filters.page = parsePositiveInt(queryParam(route.query.page), 1)
  const pageSize = parsePositiveInt(queryParam(route.query.pageSize), 20)
  filters.pageSize = pageSize > 50 ? 50 : pageSize
  applied.username = filters.username
  applied.problemId = filters.problemId
  applied.status = filters.status
  applied.language = filters.language
  applied.verdict = filters.verdict
  applied.page = filters.page
  applied.pageSize = filters.pageSize
}

function commitDraft() {
  applied.username = filters.username
  applied.problemId = filters.problemId
  applied.status = filters.status
  applied.language = filters.language
  applied.verdict = filters.verdict
  applied.page = filters.page
  applied.pageSize = filters.pageSize
}

function buildQuery(): Record<string, string> {
  const query: Record<string, string> = {}
  if (applied.username.trim()) {
    query.username = applied.username.trim()
  }
  if (applied.problemId.trim()) {
    query.problemId = applied.problemId.trim()
  }
  if (applied.status) {
    query.status = applied.status
  }
  if (applied.language) {
    query.language = applied.language
  }
  if (applied.verdict) {
    query.verdict = applied.verdict
  }
  if (applied.page !== 1) {
    query.page = String(applied.page)
  }
  if (applied.pageSize !== 20) {
    query.pageSize = String(applied.pageSize)
  }
  return query
}

function syncQuery() {
  applyingQuery = true
  void router.replace({ query: buildQuery() }).finally(() => {
    applyingQuery = false
  })
}

function stopRefresh() {
  if (refreshTimer !== null) {
    window.clearTimeout(refreshTimer)
    refreshTimer = null
  }
}

function scheduleRefresh() {
  stopRefresh()
  if (!hasUnfinished.value) {
    return
  }
  refreshTimer = window.setTimeout(() => {
    void loadList(true)
  }, 3000)
}

async function loadList(silent = false) {
  const current = ++requestSeq
  if (!silent) {
    loading.value = true
    loadError.value = ''
  }
  try {
    const result = await fetchAdminSubmissions({
      page: applied.page,
      pageSize: applied.pageSize,
      username: applied.username,
      problemId: applied.problemId,
      status: applied.status,
      language: applied.language,
      verdict: applied.verdict,
    })
    if (current !== requestSeq) {
      return
    }
    items.value = result.list ?? []
    total.value = result.total ?? 0
    loadError.value = ''
  } catch (error) {
    if (current !== requestSeq) {
      return
    }
    if (!silent) {
      items.value = []
      total.value = 0
    }
    loadError.value = resolveErrorMessage(error)
    ElMessage.error(loadError.value)
  } finally {
    if (current === requestSeq) {
      loading.value = false
      scheduleRefresh()
    }
  }
}

function onSearch() {
  filters.page = 1
  commitDraft()
  syncQuery()
  void loadList()
}

function onReset() {
  filters.username = ''
  filters.problemId = ''
  filters.status = ''
  filters.language = ''
  filters.verdict = ''
  filters.page = 1
  filters.pageSize = 20
  commitDraft()
  syncQuery()
  void loadList()
}

function onPageChange(page: number) {
  filters.page = page
  applied.page = page
  syncQuery()
  void loadList()
}

function onPageSizeChange(pageSize: number) {
  filters.pageSize = pageSize
  filters.page = 1
  applied.pageSize = pageSize
  applied.page = 1
  syncQuery()
  void loadList()
}

function openDetail(row: AdminSubmissionListItem) {
  void router.push(`/submissions/${row.id}`)
}

watch(
  () => route.query,
  () => {
    if (applyingQuery) {
      return
    }
    readQuery()
    void loadList()
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  requestSeq += 1
  stopRefresh()
})
</script>

<template>
  <section class="admin-submission-list">
    <div class="page-head">
      <div>
        <h1>提交管理</h1>
        <p>按用户、题目、状态、语言和结论筛选全站提交。</p>
      </div>
    </div>

    <el-form
      class="filters"
      inline
      @submit.prevent="onSearch"
    >
      <el-form-item label="用户名">
        <el-input
          v-model="filters.username"
          clearable
          placeholder="精确匹配"
        />
      </el-form-item>
      <el-form-item label="题目 ID">
        <el-input
          v-model="filters.problemId"
          clearable
          placeholder="精确匹配"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select
          v-model="filters.status"
          clearable
          placeholder="全部"
          style="width: 140px"
        >
          <el-option
            v-for="item in SUBMISSION_STATUSES"
            :key="item"
            :label="STATUS_LABELS[item]"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="语言">
        <el-select
          v-model="filters.language"
          clearable
          placeholder="全部"
          style="width: 140px"
        >
          <el-option
            v-for="item in PROBLEM_LANGUAGES"
            :key="item"
            :label="LANGUAGE_LABELS[item]"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="结论">
        <el-select
          v-model="filters.verdict"
          clearable
          placeholder="全部"
          style="width: 140px"
        >
          <el-option
            v-for="item in SUBMISSION_VERDICTS"
            :key="item"
            :label="VERDICT_LABELS[item]"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          native-type="submit"
        >
          筛选
        </el-button>
        <el-button @click="onReset">
          重置
        </el-button>
      </el-form-item>
    </el-form>

    <el-alert
      v-if="loadError"
      :title="loadError"
      type="error"
      show-icon
      :closable="false"
    />

    <el-table
      v-loading="loading"
      :data="items"
      stripe
      empty-text="暂无提交"
      class="clickable-table"
      @row-click="openDetail"
    >
      <el-table-column
        label="提交 ID"
        min-width="180"
      >
        <template #default="{ row }">
          {{ row.id }}
        </template>
      </el-table-column>
      <el-table-column
        label="用户"
        min-width="140"
      >
        <template #default="{ row }">
          {{ displayText(row.username) }}
          <span
            v-if="row.nickname"
            class="nickname"
          >
            （{{ row.nickname }}）
          </span>
        </template>
      </el-table-column>
      <el-table-column
        label="题目"
        min-width="160"
      >
        <template #default="{ row }">
          {{ displayText(row.problemTitle) }}
        </template>
      </el-table-column>
      <el-table-column
        label="结论"
        width="120"
      >
        <template #default="{ row }">
          <VerdictTag
            :status="row.status"
            :verdict="row.verdict"
          />
        </template>
      </el-table-column>
      <el-table-column
        label="语言"
        width="100"
      >
        <template #default="{ row }">
          {{ languageLabel(row.language) }}
        </template>
      </el-table-column>
      <el-table-column
        label="耗时"
        width="110"
      >
        <template #default="{ row }">
          {{ formatTimeUsed(row.timeUsedMs) }}
        </template>
      </el-table-column>
      <el-table-column
        label="内存"
        width="110"
      >
        <template #default="{ row }">
          {{ formatMemoryUsed(row.memoryUsedKb) }}
        </template>
      </el-table-column>
      <el-table-column
        label="失败用例"
        width="100"
      >
        <template #default="{ row }">
          {{ displayText(row.failedCaseSeq) }}
        </template>
      </el-table-column>
      <el-table-column
        label="提交时间"
        min-width="180"
      >
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :current-page="applied.page"
        :page-size="applied.pageSize"
        :page-sizes="[10, 20, 50]"
        @current-change="onPageChange"
        @size-change="onPageSizeChange"
      />
    </div>
  </section>
</template>

<style scoped>
.admin-submission-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head h1 {
  margin: 0 0 8px;
  font-size: 24px;
}

.page-head p {
  margin: 0;
  color: #4b5563;
}

.filters {
  padding: 12px 12px 0;
  background: #fff;
  border-radius: 8px;
}

.pager {
  display: flex;
  justify-content: flex-end;
}

.nickname {
  color: #6b7280;
}

.clickable-table :deep(.el-table__row) {
  cursor: pointer;
}
</style>
