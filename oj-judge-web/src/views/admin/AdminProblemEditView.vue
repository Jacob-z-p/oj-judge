<!--
  管理端题目创建 / 编辑：题面、标签、限制、语言、参考说明、用例，以及发布下架删除。
  @author jacobzp
-->
<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  archiveAdminProblem,
  createAdminProblem,
  deleteAdminProblem,
  fetchAdminProblemDetail,
  publishAdminProblem,
  replaceAdminProblemCases,
  updateAdminProblem,
  type AdminProblemCase,
  type AdminProblemWriteRequest,
} from '../../api/adminProblem'
import { resolveErrorMessage } from '../../api/error'
import MarkdownView from '../../components/MarkdownView.vue'
import {
  DEFAULT_LANGUAGES,
  DEFAULT_MEMORY_LIMIT_KB,
  DEFAULT_TIME_LIMIT_MS,
  DIFFICULTY_LABELS,
  LANGUAGE_LABELS,
  PROBLEM_DIFFICULTIES,
  PROBLEM_LANGUAGES,
  STATUS_LABELS,
  isProblemStatus,
  type ProblemDifficulty,
  type ProblemLanguage,
} from '../../problem/constants'

const route = useRoute()
const router = useRouter()

const isCreate = computed(() => route.name === 'admin-problem-new')
const problemId = computed(() => String(route.params.id ?? ''))

const formRef = ref<FormInstance>()
const loading = ref(false)
const saving = ref(false)
const savingCases = ref(false)
const acting = ref(false)
const loadError = ref('')
const status = ref('draft')
const previewStatement = ref(false)

const form = reactive({
  title: '',
  slug: '',
  difficulty: 'easy' as ProblemDifficulty,
  tags: [] as string[],
  statementMd: '',
  inputDesc: '',
  outputDesc: '',
  answerMd: '',
  timeLimitMs: DEFAULT_TIME_LIMIT_MS,
  memoryLimitKb: DEFAULT_MEMORY_LIMIT_KB,
  languages: [...DEFAULT_LANGUAGES] as ProblemLanguage[],
})

const cases = ref<AdminProblemCase[]>([createEmptyCase(1)])

const rules: FormRules<typeof form> = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { min: 1, max: 128, message: '标题长度为 1 到 128', trigger: 'blur' },
  ],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  statementMd: [{ required: true, message: '请输入题面', trigger: 'blur' }],
  timeLimitMs: [
    { required: true, message: '请输入时间限制', trigger: 'change' },
    {
      validator: (_rule, value: number, callback) => {
        if (value < 100 || value > 15000) {
          callback(new Error('时间限制范围为 100 到 15000 毫秒'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
  memoryLimitKb: [
    { required: true, message: '请输入内存限制', trigger: 'change' },
    {
      validator: (_rule, value: number, callback) => {
        if (value < 16384 || value > 1048576) {
          callback(new Error('内存限制范围为 16384 到 1048576 KB'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
  languages: [
    {
      validator: (_rule, value: string[], callback) => {
        if (!value?.length) {
          callback(new Error('至少选择一种语言'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

const statusLabel = computed(() => {
  return isProblemStatus(status.value) ? STATUS_LABELS[status.value] : status.value
})

function createEmptyCase(seq: number): AdminProblemCase {
  return {
    seq,
    inputData: '',
    outputData: '',
    sample: seq === 1,
    score: 0,
  }
}

function resequenceCases() {
  cases.value = cases.value.map((item, index) => ({
    ...item,
    seq: index + 1,
  }))
}

function addCase() {
  if (cases.value.length >= 50) {
    ElMessage.warning('用例最多 50 条')
    return
  }
  cases.value.push(createEmptyCase(cases.value.length + 1))
}

function removeCase(index: number) {
  cases.value.splice(index, 1)
  if (cases.value.length === 0) {
    cases.value.push(createEmptyCase(1))
    return
  }
  resequenceCases()
}

function resetCreateForm() {
  form.title = ''
  form.slug = ''
  form.difficulty = 'easy'
  form.tags = []
  form.statementMd = ''
  form.inputDesc = ''
  form.outputDesc = ''
  form.answerMd = ''
  form.timeLimitMs = DEFAULT_TIME_LIMIT_MS
  form.memoryLimitKb = DEFAULT_MEMORY_LIMIT_KB
  form.languages = [...DEFAULT_LANGUAGES]
  status.value = 'draft'
  cases.value = [createEmptyCase(1)]
  loadError.value = ''
}

function buildPayload(): AdminProblemWriteRequest {
  return {
    title: form.title.trim(),
    slug: form.slug.trim() || null,
    difficulty: form.difficulty,
    tags: form.tags.map((item) => item.trim()).filter(Boolean),
    statementMd: form.statementMd,
    inputDesc: form.inputDesc,
    outputDesc: form.outputDesc,
    answerMd: form.answerMd.trim() ? form.answerMd : null,
    timeLimitMs: form.timeLimitMs,
    memoryLimitKb: form.memoryLimitKb,
    languages: [...form.languages],
  }
}

function validateCases(): string | null {
  if (cases.value.length < 1 || cases.value.length > 50) {
    return '用例数量须为 1 到 50 条'
  }
  for (let index = 0; index < cases.value.length; index += 1) {
    const item = cases.value[index]
    if (item.seq !== index + 1) {
      return '用例序号必须从 1 开始连续'
    }
    if (item.inputData == null || item.outputData == null) {
      return `第 ${item.seq} 组用例输入输出不能为空`
    }
  }
  return null
}

async function loadDetail() {
  if (isCreate.value) {
    resetCreateForm()
    return
  }
  loading.value = true
  loadError.value = ''
  try {
    const detail = await fetchAdminProblemDetail(problemId.value)
    form.title = detail.title
    form.slug = detail.slug ?? ''
    form.difficulty = (detail.difficulty as ProblemDifficulty) || 'easy'
    form.tags = [...(detail.tags ?? [])]
    form.statementMd = detail.statementMd ?? ''
    form.inputDesc = detail.inputDesc ?? ''
    form.outputDesc = detail.outputDesc ?? ''
    form.answerMd = detail.answerMd ?? ''
    form.timeLimitMs = detail.timeLimitMs ?? DEFAULT_TIME_LIMIT_MS
    form.memoryLimitKb = detail.memoryLimitKb ?? DEFAULT_MEMORY_LIMIT_KB
    form.languages = (detail.languages ?? DEFAULT_LANGUAGES).filter((item): item is ProblemLanguage =>
      (PROBLEM_LANGUAGES as readonly string[]).includes(item),
    )
    if (form.languages.length === 0) {
      form.languages = [...DEFAULT_LANGUAGES]
    }
    status.value = detail.status || 'draft'
    cases.value =
      detail.cases?.length > 0
        ? detail.cases
            .slice()
            .sort((a, b) => a.seq - b.seq)
            .map((item, index) => ({
              id: item.id,
              seq: index + 1,
              inputData: item.inputData ?? '',
              outputData: item.outputData ?? '',
              sample: Boolean(item.sample),
              score: item.score ?? 0,
            }))
        : [createEmptyCase(1)]
  } catch (error) {
    loadError.value = resolveErrorMessage(error)
  } finally {
    loading.value = false
  }
}

async function onSaveProblem() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const payload = buildPayload()
    if (isCreate.value) {
      const created = await createAdminProblem(payload)
      ElMessage.success('题目已创建，请继续维护用例后发布')
      await router.replace(`/admin/problems/${created.id}`)
      return
    }
    await updateAdminProblem(problemId.value, payload)
    ElMessage.success('题目已保存')
    await loadDetail()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    saving.value = false
  }
}

async function onSaveCases() {
  if (isCreate.value) {
    ElMessage.warning('请先创建题目，再保存用例')
    return
  }
  const caseError = validateCases()
  if (caseError) {
    ElMessage.error(caseError)
    return
  }
  savingCases.value = true
  try {
    await replaceAdminProblemCases(
      problemId.value,
      cases.value.map((item) => ({
        seq: item.seq,
        inputData: item.inputData,
        outputData: item.outputData,
        sample: item.sample,
        score: item.score ?? 0,
      })),
    )
    ElMessage.success('用例已保存')
    await loadDetail()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    savingCases.value = false
  }
}

async function onPublish() {
  acting.value = true
  try {
    await publishAdminProblem(problemId.value)
    ElMessage.success('已发布')
    await loadDetail()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    acting.value = false
  }
}

async function onArchive() {
  acting.value = true
  try {
    await archiveAdminProblem(problemId.value)
    ElMessage.success('已下架')
    await loadDetail()
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    acting.value = false
  }
}

async function onDelete() {
  try {
    await ElMessageBox.confirm('确认删除该题目？删除后管理端默认列表不再出现。', '删除题目', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  acting.value = true
  try {
    await deleteAdminProblem(problemId.value)
    ElMessage.success('已删除')
    await router.replace('/admin/problems')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    acting.value = false
  }
}

watch(
  () => [route.name, route.params.id],
  () => {
    void loadDetail()
  },
  { immediate: true },
)
</script>

<template>
  <section
    v-loading="loading"
    class="admin-problem-edit"
  >
    <div class="page-head">
      <div>
        <h1>{{ isCreate ? '创建题目' : `编辑题目 ${problemId}` }}</h1>
        <p v-if="!isCreate">
          当前状态：{{ statusLabel }}。发布和下架请使用专用操作，保存题面不会改状态。
        </p>
        <p v-else>
          创建后状态为草稿。请保存用例后再发布。
        </p>
      </div>
      <div class="head-actions">
        <el-button @click="router.push('/admin/problems')">
          返回列表
        </el-button>
        <el-button
          v-if="!isCreate && status !== 'published'"
          type="success"
          :loading="acting"
          @click="onPublish"
        >
          发布
        </el-button>
        <el-button
          v-if="!isCreate && status === 'published'"
          type="warning"
          :loading="acting"
          @click="onArchive"
        >
          下架
        </el-button>
        <el-button
          v-if="!isCreate"
          type="danger"
          :loading="acting"
          @click="onDelete"
        >
          删除
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="loadError"
      :title="loadError"
      type="error"
      show-icon
      :closable="false"
    />

    <el-form
      v-else
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="108px"
      class="edit-form"
    >
      <el-form-item
        label="标题"
        prop="title"
      >
        <el-input
          v-model="form.title"
          maxlength="128"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="Slug">
        <el-input
          v-model="form.slug"
          maxlength="128"
          placeholder="可选，建议小写字母、数字和连字符"
        />
      </el-form-item>
      <el-form-item
        label="难度"
        prop="difficulty"
      >
        <el-radio-group v-model="form.difficulty">
          <el-radio-button
            v-for="item in PROBLEM_DIFFICULTIES"
            :key="item"
            :value="item"
          >
            {{ DIFFICULTY_LABELS[item] }}
          </el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="标签">
        <el-select
          v-model="form.tags"
          multiple
          filterable
          allow-create
          default-first-option
          placeholder="输入后回车添加"
        />
      </el-form-item>
      <el-form-item
        label="支持语言"
        prop="languages"
      >
        <el-checkbox-group v-model="form.languages">
          <el-checkbox
            v-for="item in PROBLEM_LANGUAGES"
            :key="item"
            :value="item"
          >
            {{ LANGUAGE_LABELS[item] }}
          </el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item
        label="时间限制"
        prop="timeLimitMs"
      >
        <el-input-number
          v-model="form.timeLimitMs"
          :min="100"
          :max="15000"
          :step="100"
        />
        <span class="unit">毫秒</span>
      </el-form-item>
      <el-form-item
        label="内存限制"
        prop="memoryLimitKb"
      >
        <el-input-number
          v-model="form.memoryLimitKb"
          :min="16384"
          :max="1048576"
          :step="1024"
        />
        <span class="unit">KB</span>
      </el-form-item>
      <el-form-item
        label="题面"
        prop="statementMd"
      >
        <div class="md-field">
          <div class="md-toolbar">
            <el-switch
              v-model="previewStatement"
              active-text="预览"
            />
          </div>
          <MarkdownView
            v-if="previewStatement"
            :source="form.statementMd"
          />
          <el-input
            v-else
            v-model="form.statementMd"
            type="textarea"
            :rows="10"
            placeholder="支持 Markdown"
          />
        </div>
      </el-form-item>
      <el-form-item label="输入说明">
        <el-input
          v-model="form.inputDesc"
          type="textarea"
          :rows="4"
        />
      </el-form-item>
      <el-form-item label="输出说明">
        <el-input
          v-model="form.outputDesc"
          type="textarea"
          :rows="4"
        />
      </el-form-item>
      <el-form-item label="参考说明">
        <el-input
          v-model="form.answerMd"
          type="textarea"
          :rows="6"
          placeholder="仅管理端可见，不会出现在公开详情"
        />
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          :loading="saving"
          @click="onSaveProblem"
        >
          {{ isCreate ? '创建题目' : '保存题面' }}
        </el-button>
      </el-form-item>
    </el-form>

    <section
      v-if="!loadError"
      class="cases-panel"
    >
      <div class="cases-head">
        <h2>用例</h2>
        <div>
          <el-button @click="addCase">
            新增用例
          </el-button>
          <el-button
            type="primary"
            :disabled="isCreate"
            :loading="savingCases"
            @click="onSaveCases"
          >
            保存用例
          </el-button>
        </div>
      </div>
      <p class="cases-hint">
        覆盖保存会重写该题全部用例，并同步公开样例。至少 1 条、最多 50 条。
      </p>
      <el-table
        :data="cases"
        border
      >
        <el-table-column
          label="序号"
          width="70"
        >
          <template #default="{ row }">
            {{ row.seq }}
          </template>
        </el-table-column>
        <el-table-column
          label="输入"
          min-width="220"
        >
          <template #default="{ row }">
            <el-input
              v-model="row.inputData"
              type="textarea"
              :rows="3"
            />
          </template>
        </el-table-column>
        <el-table-column
          label="输出"
          min-width="220"
        >
          <template #default="{ row }">
            <el-input
              v-model="row.outputData"
              type="textarea"
              :rows="3"
            />
          </template>
        </el-table-column>
        <el-table-column
          label="样例"
          width="90"
        >
          <template #default="{ row }">
            <el-switch v-model="row.sample" />
          </template>
        </el-table-column>
        <el-table-column
          label="分值"
          width="120"
        >
          <template #default="{ row }">
            <el-input-number
              v-model="row.score"
              :min="0"
              :step="1"
            />
          </template>
        </el-table-column>
        <el-table-column
          label="操作"
          width="90"
        >
          <template #default="{ $index }">
            <el-button
              link
              type="danger"
              @click="removeCase($index)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </section>
</template>

<style scoped>
.admin-problem-edit {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.page-head h1 {
  margin: 0 0 8px;
  font-size: 24px;
}

.page-head p {
  margin: 0;
  color: #4b5563;
}

.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.edit-form,
.cases-panel {
  padding: 16px;
  background: #fff;
  border-radius: 8px;
}

.unit {
  margin-left: 8px;
  color: #6b7280;
}

.md-field {
  width: 100%;
}

.md-toolbar {
  margin-bottom: 8px;
}

.cases-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.cases-head h2 {
  margin: 0;
  font-size: 18px;
}

.cases-hint {
  margin: 0 0 12px;
  color: #6b7280;
}
</style>
