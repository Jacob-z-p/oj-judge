<!--
  题目列表：关键词、标签、难度筛选与分页。通过率按 0 到 1 的小数展示为百分比。
  @author jacobzp
-->
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchProblemList, type ProblemListItem } from '../api/problem'
import { resolveErrorMessage } from '../api/error'
import {
  DIFFICULTY_LABELS,
  PROBLEM_DIFFICULTIES,
  formatAcceptRate,
  isProblemDifficulty,
} from '../problem/constants'

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const items = ref<ProblemListItem[]>([])
const total = ref(0)

const filters = reactive({
  keyword: '',
  tag: '',
  difficulty: '' as '' | (typeof PROBLEM_DIFFICULTIES)[number],
  page: 1,
  pageSize: 20,
})

function difficultyLabel(value: string): string {
  return isProblemDifficulty(value) ? DIFFICULTY_LABELS[value] : value
}

function difficultyType(value: string): 'success' | 'warning' | 'danger' | 'info' {
  if (value === 'easy') {
    return 'success'
  }
  if (value === 'medium') {
    return 'warning'
  }
  if (value === 'hard') {
    return 'danger'
  }
  return 'info'
}

async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchProblemList({
      page: filters.page,
      pageSize: filters.pageSize,
      keyword: filters.keyword.trim(),
      tag: filters.tag.trim(),
      difficulty: filters.difficulty,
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
  filters.tag = ''
  filters.difficulty = ''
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

function openProblem(row: ProblemListItem) {
  void router.push(`/problems/${row.id}`)
}

onMounted(() => {
  void loadList()
})
</script>

<template>
  <section class="problem-list">
    <div class="page-head">
      <h1>题目列表</h1>
      <p>浏览已发布题目，可按关键词、标签和难度筛选。</p>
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
          @keyup.enter="onSearch"
        />
      </el-form-item>
      <el-form-item label="标签">
        <el-input
          v-model="filters.tag"
          clearable
          placeholder="例如 入门"
          @keyup.enter="onSearch"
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
      empty-text="暂无已发布题目"
      @row-click="openProblem"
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
        label="标题"
        min-width="220"
      >
        <template #default="{ row }">
          <router-link
            class="title-link"
            :to="`/problems/${row.id}`"
            @click.stop
          >
            {{ row.title }}
          </router-link>
        </template>
      </el-table-column>
      <el-table-column
        label="难度"
        width="100"
      >
        <template #default="{ row }">
          <el-tag
            :type="difficultyType(row.difficulty)"
            size="small"
          >
            {{ difficultyLabel(row.difficulty) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="通过率"
        width="100"
      >
        <template #default="{ row }">
          {{ formatAcceptRate(row.acceptRate) }}
        </template>
      </el-table-column>
      <el-table-column
        label="标签"
        min-width="180"
      >
        <template #default="{ row }">
          <el-tag
            v-for="tag in row.tags || []"
            :key="tag"
            class="tag"
            size="small"
            type="info"
          >
            {{ tag }}
          </el-tag>
          <span v-if="!row.tags?.length">—</span>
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
.problem-list {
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

.title-link {
  color: #2563eb;
  text-decoration: none;
}

.tag {
  margin-right: 6px;
}

.pager {
  display: flex;
  justify-content: flex-end;
}

:deep(.el-table__row) {
  cursor: pointer;
}
</style>
