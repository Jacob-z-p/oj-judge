<!--
  提交详情：按 access 展示代码与错误摘要，未结束时轮询，本人可返回题目。
  @author jacobzp
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CodeEditor from '../components/CodeEditor.vue'
import VerdictTag from '../components/VerdictTag.vue'
import { useSubmissionPolling } from '../submission/useSubmissionPolling'
import {
  displayText,
  formatDateTime,
  formatMemoryUsed,
  formatTimeUsed,
  languageLabel,
} from '../submission/constants'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const submissionId = computed(() => String(route.params.id ?? ''))

const {
  detail,
  loading,
  loadError,
  notFound,
  timedOut,
  canRetry,
  polling,
  refresh,
} = useSubmissionPolling(submissionId)

const canSeeCode = computed(() => detail.value?.access === 'OWNER' || detail.value?.access === 'ADMIN')
const isAdminView = computed(() => detail.value?.access === 'ADMIN')
const isOwner = computed(() => {
  const currentId = auth.user?.id
  const ownerId = detail.value?.userId
  return Boolean(currentId && ownerId && currentId === ownerId)
})

const errorSummary = computed(() => {
  const current = detail.value
  if (!current || !canSeeCode.value) {
    return ''
  }
  if (current.verdict === 'CE' && current.compileMessage) {
    return current.compileMessage
  }
  return current.message ?? current.compileMessage ?? ''
})

const problemLink = computed(() => {
  if (!detail.value) {
    return '/problems'
  }
  return `/problems/${detail.value.problemId}`
})

function goBackToProblem() {
  if (!detail.value) {
    return
  }
  void router.push({
    path: `/problems/${detail.value.problemId}`,
    query: { language: detail.value.language },
  })
}
</script>

<template>
  <section
    v-loading="loading && !detail"
    class="submission-detail"
  >
    <el-result
      v-if="notFound"
      icon="warning"
      title="提交不存在"
      :sub-title="loadError || '该提交不存在或当前不可见'"
    >
      <template #extra>
        <el-button
          type="primary"
          @click="router.push('/submissions')"
        >
          返回提交记录
        </el-button>
      </template>
    </el-result>

    <template v-else-if="detail">
      <header class="page-head">
        <div>
          <h1>提交详情</h1>
          <p>提交 ID {{ detail.id }}</p>
        </div>
        <div class="actions">
          <el-button
            v-if="isOwner"
            @click="goBackToProblem"
          >
            返回题目
          </el-button>
          <el-button @click="router.push('/submissions')">
            提交记录
          </el-button>
        </div>
      </header>

      <el-alert
        v-if="timedOut"
        title="判题时间较长"
        type="warning"
        show-icon
        :closable="false"
      >
        <el-button
          type="primary"
          link
          @click="refresh"
        >
          刷新
        </el-button>
      </el-alert>

      <el-alert
        v-else-if="loadError && canRetry"
        :title="loadError"
        type="error"
        show-icon
        :closable="false"
      >
        <el-button
          type="primary"
          link
          @click="refresh"
        >
          重试
        </el-button>
      </el-alert>

      <el-descriptions
        :column="2"
        border
        class="summary"
      >
        <el-descriptions-item label="题目">
          <router-link :to="problemLink">
            {{ displayText(detail.problemTitle) }}
          </router-link>
        </el-descriptions-item>
        <el-descriptions-item label="提交者">
          {{ displayText(detail.nickname) }}
        </el-descriptions-item>
        <el-descriptions-item label="语言">
          {{ languageLabel(detail.language) }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          {{ displayText(detail.status) }}
        </el-descriptions-item>
        <el-descriptions-item label="结论">
          <VerdictTag
            :status="detail.status"
            :verdict="detail.verdict"
          />
          <span
            v-if="polling"
            class="polling-hint"
          >
            正在获取最新结果
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="耗时">
          {{ formatTimeUsed(detail.timeUsedMs) }}
        </el-descriptions-item>
        <el-descriptions-item label="内存">
          {{ formatMemoryUsed(detail.memoryUsedKb) }}
        </el-descriptions-item>
        <el-descriptions-item label="提交时间">
          {{ formatDateTime(detail.createdAt) }}
        </el-descriptions-item>
        <el-descriptions-item label="完成时间">
          {{ formatDateTime(detail.judgedAt) }}
        </el-descriptions-item>
        <el-descriptions-item
          v-if="isAdminView"
          label="失败用例"
        >
          {{ displayText(detail.failedCaseSeq) }}
        </el-descriptions-item>
        <el-descriptions-item
          v-if="isAdminView"
          label="重试次数"
        >
          {{ displayText(detail.retryCount) }}
        </el-descriptions-item>
      </el-descriptions>

      <section
        v-if="canSeeCode"
        class="panel"
      >
        <h2>源代码</h2>
        <div class="editor-wrap">
          <CodeEditor
            :model-value="detail.code ?? ''"
            :language="detail.language"
            read-only
          />
        </div>
      </section>
      <el-alert
        v-else
        title="代码仅提交者本人可见"
        type="info"
        show-icon
        :closable="false"
      />

      <section
        v-if="canSeeCode && errorSummary"
        class="panel"
      >
        <h2>错误摘要</h2>
        <pre class="message">{{ errorSummary }}</pre>
      </section>

      <section
        v-if="isAdminView"
        class="panel"
      >
        <h2>逐用例结果</h2>
        <el-table
          :data="detail.judgeInfo?.cases ?? []"
          stripe
          empty-text="暂无用例结果"
        >
          <el-table-column
            prop="seq"
            label="序号"
            width="80"
          />
          <el-table-column
            label="结论"
            width="120"
          >
            <template #default="{ row }">
              <VerdictTag
                status="FINISHED"
                :verdict="row.verdict"
              />
            </template>
          </el-table-column>
          <el-table-column
            label="耗时"
            width="120"
          >
            <template #default="{ row }">
              {{ formatTimeUsed(row.timeUsedMs) }}
            </template>
          </el-table-column>
          <el-table-column label="内存">
            <template #default="{ row }">
              {{ formatMemoryUsed(row.memoryUsedKb) }}
            </template>
          </el-table-column>
        </el-table>
      </section>
    </template>

    <el-result
      v-else-if="loadError"
      icon="error"
      title="无法加载提交"
      :sub-title="loadError"
    >
      <template #extra>
        <el-button
          v-if="canRetry"
          type="primary"
          @click="refresh"
        >
          重试
        </el-button>
        <el-button @click="router.push('/submissions')">
          返回提交记录
        </el-button>
      </template>
    </el-result>
  </section>
</template>

<style scoped>
.submission-detail {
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

.actions {
  display: flex;
  gap: 8px;
}

.summary {
  background: #fff;
}

.polling-hint {
  margin-left: 8px;
  color: #6b7280;
  font-size: 13px;
}

.panel {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
}

.panel h2 {
  margin: 0 0 12px;
  font-size: 18px;
}

.editor-wrap {
  min-height: 360px;
}

.message {
  margin: 0;
  padding: 12px;
  background: #f6f8fa;
  border-radius: 6px;
  white-space: pre-wrap;
  word-break: break-word;
}

a {
  color: #2563eb;
  text-decoration: none;
}
</style>
