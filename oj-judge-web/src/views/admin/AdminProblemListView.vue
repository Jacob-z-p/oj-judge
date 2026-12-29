<!--
  管理端题目列表：按状态、关键词、难度筛选，并提供发布、下架、删除入口。
  @author jacobzp
-->
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  archiveAdminProblem,
  deleteAdminProblem,
  fetchAdminProblemList,
  publishAdminProblem,
  type AdminProblemListItem,
} from '../../api/adminProblem'
import { resolveErrorMessage } from '../../api/error'
import {
  DIFFICULTY_LABELS,
  PROBLEM_DIFFICULTIES,
  PROBLEM_STATUSES,
  STATUS_LABELS,
  isProblemDifficulty,
  isProblemStatus,
} from '../../problem/constants'

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const items = ref<AdminProblemListItem[]>([])
const total = ref(0)
const actingId = ref('')

const filters = reactive({
  keyword: '',
  difficulty: '' as '' | (typeof PROBLEM_DIFFICULTIES)[number],
  status: '' as '' | (typeof PROBLEM_STATUSES)[number],
  page: 1,
  pageSize: 20,
})

function difficultyLabel(value: string): string {
  return isProblemDifficulty(value) ? DIFFICULTY_LABELS[value] : value
}

function statusLabel(value: string): string {
  return isProblemStatus(value) ? STATUS_LABELS[value] : value
}

function statusType(value: string): 'success' | 'warning' | 'info' {
  if (value === 'published') {
    return 'success'
  }
  if (value === 'archived') {
    return 'warning'
  }
  return 'info'
}

async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchAdminProblemList({
      page: filters.page,
      pageSize: filters.pageSize,
      keyword: filters.keyword.trim(),
      difficulty: filters.difficulty,
      status: filters.status,
    })
    items.value = result.list ?? []
    total.value = result.total ?? 0
  } catch (error) {
    items.value = []
    total.value = 0
    loadError.value = resolveErrorMessage(error)
    ElMessage.error(loadError.value)
  } finally {
    loading.value = false
  }
}

function onSearch() {
  filters.page = 1
  void loadList()
}

function onReset() {
  filters.keyword = ''
  filters.difficulty = ''
  filters.status = ''
  filters.page = 1
  void loadList()
}

function onPageChange(page: number) {
  filters.page = page
  void loadList()
}

function onPageSizeChange(pageSize: number) {
  filters.pageSize = pageSize
  filters.page = 1
  void loadList()
}

function openEdit(row: AdminProblemListItem) {
  void router.push(`/admin/problems/${row.id}`)
}

async function onPublish(row: AdminProblemListItem) {
  actingId.value = String(row.id)
  try {
    await publishAdminProblem(String(row.id))
    ElMessage.success('已发布')
    await loadList()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    actingId.value = ''
  }
}

async function onArchive(row: AdminProblemListItem) {
  actingId.value = String(row.id)
  try {
    await archiveAdminProblem(String(row.id))
    ElMessage.success('已下架')
    await loadList()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    actingId.value = ''
  }
}

async function onDelete(row: AdminProblemListItem) {
  try {
    await ElMessageBox.confirm(`确认删除题目「${row.title}」？删除后公开列表与管理列表都不再显示。`, '删除题目', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  actingId.value = String(row.id)
  try {
    await deleteAdminProblem(String(row.id))
    ElMessage.success('已删除')
    await loadList()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    actingId.value = ''
  }
}

onMounted(() => {
  void loadList()
})
</script>

<template>
  <section class="admin-problem-list">
    <div class="page-head">
      <div>
        <h1>题目管理</h1>
        <p>维护草稿、已发布和已下架题目。</p>
      </div>
      <el-button
        type="primary"
        @click="router.push('/admin/problems/new')"
      >
        创建题目
      </el-button>
    </div>

    <el-form
      class="filters"
      inline
      @submit.prevent="onSearch"
    >
      <el-form-item label="关键词">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="按标题搜索"
        />
      </el-form-item>
      <el-form-item label="难度">
        <el-select
          v-model="filters.difficulty"
          clearable
          placeholder="全部"
          style="width: 140px"
        >
          <el-option
            v-for="item in PROBLEM_DIFFICULTIES"
            :key="item"
            :label="DIFFICULTY_LABELS[item]"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select
          v-model="filters.status"
          clearable
          placeholder="全部"
          style="width: 140px"
        >
          <el-option
            v-for="item in PROBLEM_STATUSES"
            :key="item"
            :label="STATUS_LABELS[item]"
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
      empty-text="暂无题目"
    >
      <el-table-column
        label="题号"
        width="120"
      >
        <template #default="{ row }">
          {{ row.id }}
        </template>
      </el-table-column>
      <el-table-column
        prop="title"
        label="标题"
        min-width="200"
      />
      <el-table-column
        label="难度"
        width="100"
      >
        <template #default="{ row }">
          {{ difficultyLabel(row.difficulty) }}
        </template>
      </el-table-column>
      <el-table-column
        label="状态"
        width="110"
      >
        <template #default="{ row }">
          <el-tag
            :type="statusType(row.status)"
            size="small"
          >
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="更新时间"
        min-width="180"
      >
        <template #default="{ row }">
          {{ row.updatedAt || '—' }}
        </template>
      </el-table-column>
      <el-table-column
        label="操作"
        width="280"
        fixed="right"
      >
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            @click="openEdit(row)"
          >
            编辑
          </el-button>
          <el-button
            v-if="row.status !== 'published'"
            link
            type="success"
            :loading="actingId === String(row.id)"
            @click="onPublish(row)"
          >
            发布
          </el-button>
          <el-button
            v-if="row.status === 'published'"
            link
            type="warning"
            :loading="actingId === String(row.id)"
            @click="onArchive(row)"
          >
            下架
          </el-button>
          <el-button
            link
            type="danger"
            :loading="actingId === String(row.id)"
            @click="onDelete(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :current-page="filters.page"
        :page-size="filters.pageSize"
        :page-sizes="[10, 20, 50]"
        @current-change="onPageChange"
        @size-change="onPageSizeChange"
      />
    </div>
  </section>
</template>

<style scoped>
.admin-problem-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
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
</style>
