<!--
  做题页：Markdown 题面、样例、语言切换、Monaco 与本地草稿。登录后可真实提交并跳转详情。
  @author jacobzp
-->
<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchProblemDetail, type ProblemPublicDetail } from '../api/problem'
import { createSubmission } from '../api/submission'
import { resolveErrorMessage } from '../api/error'
import CodeEditor from '../components/CodeEditor.vue'
import MarkdownView from '../components/MarkdownView.vue'
import {
  DIFFICULTY_LABELS,
  LANGUAGE_LABELS,
  draftStorageKey,
  formatAcceptRate,
  formatMemoryLimit,
  isProblemDifficulty,
  isProblemLanguage,
  languageTemplate,
} from '../problem/constants'
import { CODE_MAX_BYTES, queryParam, utf8ByteLength } from '../submission/constants'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(false)
const loadError = ref('')
const problem = ref<ProblemPublicDetail | null>(null)
const language = ref('cpp')
const code = ref('')
const applyingDraft = ref(false)
const submitting = ref(false)

let saveTimer: number | null = null

const problemId = computed(() => String(route.params.id ?? ''))

const languageOptions = computed(() => {
  const langs = problem.value?.languages?.filter(Boolean) ?? []
  return langs.length > 0 ? langs : ['cpp', 'java', 'python', 'go']
})

const difficultyLabel = computed(() => {
  const value = problem.value?.difficulty ?? ''
  return isProblemDifficulty(value) ? DIFFICULTY_LABELS[value] : value
})

function languageLabel(value: string): string {
  return isProblemLanguage(value) ? LANGUAGE_LABELS[value] : value
}

function readDraft(id: string, lang: string): string | null {
  return localStorage.getItem(draftStorageKey(id, lang))
}

function writeDraft(id: string, lang: string, value: string) {
  localStorage.setItem(draftStorageKey(id, lang), value)
}

function loadLanguageDraft(id: string, lang: string) {
  applyingDraft.value = true
  code.value = readDraft(id, lang) ?? languageTemplate(lang)
  applyingDraft.value = false
}

function persistCurrentDraft() {
  if (!problem.value || !language.value) {
    return
  }
  writeDraft(problemId.value, language.value, code.value)
}

function scheduleSave() {
  if (saveTimer !== null) {
    window.clearTimeout(saveTimer)
  }
  saveTimer = window.setTimeout(() => {
    persistCurrentDraft()
    saveTimer = null
  }, 300)
}

function resolveInitialLanguage(): string {
  const requested = queryParam(route.query.language)
  if (requested && languageOptions.value.includes(requested)) {
    return requested
  }
  return languageOptions.value[0] ?? 'cpp'
}

async function loadProblem() {
  loading.value = true
  loadError.value = ''
  problem.value = null
  try {
    const detail = await fetchProblemDetail(problemId.value)
    problem.value = detail
    const initialLanguage = resolveInitialLanguage()
    language.value = initialLanguage
    loadLanguageDraft(problemId.value, initialLanguage)
  } catch (error) {
    loadError.value = resolveErrorMessage(error)
  } finally {
    loading.value = false
  }
}

function onLanguageChange(next: string) {
  persistCurrentDraft()
  language.value = next
  loadLanguageDraft(problemId.value, next)
}

function goMySubmissions() {
  void router.push({
    path: '/submissions',
    query: { problemId: problemId.value },
  })
}

async function onSubmit() {
  if (!auth.isLoggedIn) {
    void router.push({
      path: '/login',
      query: { redirect: `/problems/${problemId.value}` },
    })
    return
  }
  persistCurrentDraft()
  if (!code.value.trim()) {
    ElMessage.warning('代码不能为空')
    return
  }
  if (utf8ByteLength(code.value) > CODE_MAX_BYTES) {
    ElMessage.warning('代码长度不能超过 64KB')
    return
  }
  submitting.value = true
  try {
    const result = await createSubmission({
      problemId: problemId.value,
      language: language.value,
      code: code.value,
    })
    await router.push(`/submissions/${result.submissionId}`)
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    submitting.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    persistCurrentDraft()
    void loadProblem()
  },
  { immediate: true },
)

watch(code, () => {
  if (applyingDraft.value || !problem.value) {
    return
  }
  scheduleSave()
})

onBeforeUnmount(() => {
  if (saveTimer !== null) {
    window.clearTimeout(saveTimer)
  }
  persistCurrentDraft()
})
</script>

<template>
  <section
    v-loading="loading"
    class="problem-detail"
  >
    <el-result
      v-if="loadError"
      icon="warning"
      title="无法打开题目"
      :sub-title="loadError"
    >
      <template #extra>
        <el-button
          type="primary"
          @click="router.push('/problems')"
        >
          返回题目列表
        </el-button>
      </template>
    </el-result>

    <div
      v-else-if="problem"
      class="workspace"
    >
      <aside class="statement-pane">
        <header class="statement-head">
          <h1>{{ problem.title }}</h1>
          <div class="meta">
            <el-tag size="small">
              {{ difficultyLabel }}
            </el-tag>
            <span>时间限制 {{ problem.timeLimitMs }} ms</span>
            <span>内存限制 {{ formatMemoryLimit(problem.memoryLimitKb) }}</span>
            <span>通过率 {{ formatAcceptRate(problem.acceptRate) }}</span>
          </div>
          <div class="tags">
            <el-tag
              v-for="tag in problem.tags || []"
              :key="tag"
              size="small"
              type="info"
            >
              {{ tag }}
            </el-tag>
          </div>
        </header>

        <section>
          <h2>题目描述</h2>
          <MarkdownView :source="problem.statementMd" />
        </section>
        <section>
          <h2>输入说明</h2>
          <MarkdownView :source="problem.inputDesc" />
        </section>
        <section>
          <h2>输出说明</h2>
          <MarkdownView :source="problem.outputDesc" />
        </section>
        <section>
          <h2>样例</h2>
          <el-empty
            v-if="!problem.samples?.length"
            description="暂无样例"
          />
          <article
            v-for="sample in problem.samples"
            :key="sample.seq"
            class="sample"
          >
            <h3>样例 {{ sample.seq }}</h3>
            <div class="sample-grid">
              <div>
                <div class="sample-label">
                  输入
                </div>
                <pre>{{ sample.input }}</pre>
              </div>
              <div>
                <div class="sample-label">
                  输出
                </div>
                <pre>{{ sample.output }}</pre>
              </div>
            </div>
          </article>
        </section>
      </aside>

      <section class="editor-pane">
        <div class="editor-toolbar">
          <el-select
            :model-value="language"
            style="width: 160px"
            @change="onLanguageChange"
          >
            <el-option
              v-for="item in languageOptions"
              :key="item"
              :label="languageLabel(item)"
              :value="item"
            />
          </el-select>
          <div class="editor-actions">
            <el-button
              v-if="auth.isLoggedIn"
              @click="goMySubmissions"
            >
              我的提交
            </el-button>
            <el-button
              type="primary"
              :loading="submitting"
              :disabled="submitting"
              @click="onSubmit"
            >
              提交
            </el-button>
          </div>
        </div>
        <p
          v-if="language === 'java'"
          class="hint"
        >
          Java 代码的类名必须为 Main。
        </p>
        <div class="editor-wrap">
          <CodeEditor
            v-model="code"
            :language="language"
          />
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.problem-detail {
  min-height: calc(100vh - 120px);
}

.workspace {
  display: grid;
  grid-template-columns: minmax(320px, 1fr) minmax(360px, 1fr);
  gap: 16px;
  min-height: calc(100vh - 120px);
}

.statement-pane,
.editor-pane {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
}

.statement-pane {
  overflow: auto;
  max-height: calc(100vh - 120px);
}

.statement-head h1 {
  margin: 0 0 8px;
  font-size: 24px;
}

.meta,
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  color: #4b5563;
  margin-bottom: 8px;
}

.statement-pane h2 {
  margin: 20px 0 8px;
  font-size: 18px;
}

.sample {
  margin-bottom: 16px;
}

.sample h3 {
  margin: 0 0 8px;
  font-size: 15px;
}

.sample-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.sample-label {
  margin-bottom: 4px;
  color: #6b7280;
  font-size: 13px;
}

.sample pre {
  margin: 0;
  padding: 10px;
  background: #f6f8fa;
  border-radius: 6px;
  white-space: pre-wrap;
  word-break: break-word;
  min-height: 64px;
}

.editor-pane {
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 120px);
}

.editor-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.editor-actions {
  display: flex;
  gap: 8px;
}

.hint {
  margin: 0 0 8px;
  color: #b45309;
  font-size: 13px;
}

.editor-wrap {
  flex: 1;
  min-height: 420px;
}

@media (max-width: 960px) {
  .workspace,
  .sample-grid {
    grid-template-columns: 1fr;
  }

  .statement-pane,
  .editor-pane {
    max-height: none;
    min-height: auto;
  }
}
</style>
