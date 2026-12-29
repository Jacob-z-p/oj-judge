<!--
  Monaco 代码编辑器。四种业务语言均为 basic language，只加载 editor worker。
  @author jacobzp
-->
<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue: string
    language: string
    readOnly?: boolean
  }>(),
  {
    readOnly: false,
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const containerRef = ref<HTMLDivElement | null>(null)

type MonacoModule = typeof import('monaco-editor/editor/editor.api')
type EditorInstance = import('monaco-editor/editor/editor.api').editor.IStandaloneCodeEditor

let monacoApi: MonacoModule | null = null
let editor: EditorInstance | null = null
let applyingExternalValue = false
let resizeObserver: ResizeObserver | null = null

async function ensureMonaco(): Promise<MonacoModule> {
  if (monacoApi) {
    return monacoApi
  }

  // monaco-editor 0.58 的 exports 把包路径映射到 esm/vs/*，不能再写旧的 esm/vs 前缀。
  const [{ default: EditorWorker }, monaco] = await Promise.all([
    import('monaco-editor/editor/editor.worker?worker'),
    import('monaco-editor/editor/editor.api'),
    import('monaco-editor/languages/definitions/cpp/register'),
    import('monaco-editor/languages/definitions/java/register'),
    import('monaco-editor/languages/definitions/python/register'),
    import('monaco-editor/languages/definitions/go/register'),
  ])

  self.MonacoEnvironment = {
    getWorker() {
      return new EditorWorker()
    },
  }

  monacoApi = monaco
  return monacoApi
}

onMounted(async () => {
  if (!containerRef.value) {
    return
  }

  const monaco = await ensureMonaco()
  editor = monaco.editor.create(containerRef.value, {
    value: props.modelValue,
    language: props.language,
    theme: 'vs',
    automaticLayout: true,
    minimap: { enabled: false },
    fontSize: 14,
    tabSize: 4,
    scrollBeyondLastLine: false,
    readOnly: props.readOnly,
  })

  editor.onDidChangeModelContent(() => {
    if (!editor || applyingExternalValue) {
      return
    }
    emit('update:modelValue', editor.getValue())
  })

  resizeObserver = new ResizeObserver(() => {
    editor?.layout()
  })
  resizeObserver.observe(containerRef.value)
})

watch(
  () => props.modelValue,
  (value) => {
    if (!editor || editor.getValue() === value) {
      return
    }
    applyingExternalValue = true
    editor.setValue(value)
    applyingExternalValue = false
  },
)

watch(
  () => props.language,
  (language) => {
    const model = editor?.getModel()
    if (!monacoApi || !model) {
      return
    }
    monacoApi.editor.setModelLanguage(model, language)
  },
)

watch(
  () => props.readOnly,
  (readOnly) => {
    editor?.updateOptions({ readOnly })
  },
)

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  resizeObserver = null
  editor?.dispose()
  editor = null
})
</script>

<template>
  <div
    ref="containerRef"
    class="code-editor"
  />
</template>

<style scoped>
.code-editor {
  width: 100%;
  height: 100%;
  min-height: 360px;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  overflow: hidden;
}
</style>
