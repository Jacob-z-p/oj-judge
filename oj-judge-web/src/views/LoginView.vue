<!--
  登录页：校验用户名密码，成功后跳转 redirect 或题目列表。
  @author jacobzp
-->
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { resolveErrorMessage } from '../api/error'
import {
  isValidPassword,
  isValidUsername,
  PASSWORD_RULE_MESSAGE,
  USERNAME_RULE_MESSAGE,
} from '../auth/validation'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!isValidUsername(value)) {
          callback(new Error(USERNAME_RULE_MESSAGE))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!isValidPassword(value)) {
          callback(new Error(PASSWORD_RULE_MESSAGE))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

function resolveRedirect(): string {
  const raw = route.query.redirect
  if (typeof raw !== 'string' || !raw.startsWith('/') || raw.startsWith('//')) {
    return '/problems'
  }
  return raw
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await auth.login({
      username: form.username,
      password: form.password,
    })
    ElMessage.success('登录成功')
    await router.replace(resolveRedirect())
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="auth-page">
    <h1>登录</h1>
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="80px"
      @submit.prevent="onSubmit"
    >
      <el-form-item
        label="用户名"
        prop="username"
      >
        <el-input
          v-model="form.username"
          autocomplete="username"
        />
      </el-form-item>
      <el-form-item
        label="密码"
        prop="password"
      >
        <el-input
          v-model="form.password"
          type="password"
          show-password
          autocomplete="current-password"
        />
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          :loading="submitting"
          native-type="submit"
        >
          登录
        </el-button>
        <router-link to="/register">
          没有账号？去注册
        </router-link>
      </el-form-item>
    </el-form>
  </section>
</template>

<style scoped>
.auth-page {
  max-width: 420px;
}

h1 {
  margin: 0 0 16px;
  font-size: 24px;
}

.el-form-item:last-child :deep(.el-form-item__content) {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
