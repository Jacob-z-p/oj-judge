<!--
  注册页：校验规则与后端一致，成功后跳转登录页。
  @author jacobzp
-->
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { register } from '../api/auth'
import { resolveErrorMessage } from '../api/error'
import {
  isValidNickname,
  isValidPassword,
  isValidUsername,
  NICKNAME_RULE_MESSAGE,
  PASSWORD_RULE_MESSAGE,
  USERNAME_RULE_MESSAGE,
} from '../auth/validation'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  username: '',
  password: '',
  nickname: '',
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
  nickname: [
    {
      validator: (_rule, value: string, callback) => {
        if (!value) {
          callback()
          return
        }
        if (!isValidNickname(value)) {
          callback(new Error(NICKNAME_RULE_MESSAGE))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const nickname = form.nickname.trim()
    await register({
      username: form.username,
      password: form.password,
      nickname: nickname || undefined,
    })
    ElMessage.success('注册成功，请登录')
    await router.replace('/login')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="auth-page">
    <h1>注册</h1>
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
          autocomplete="new-password"
        />
      </el-form-item>
      <el-form-item
        label="昵称"
        prop="nickname"
      >
        <el-input
          v-model="form.nickname"
          maxlength="32"
          placeholder="可选，缺省与用户名相同"
        />
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          :loading="submitting"
          native-type="submit"
        >
          注册
        </el-button>
        <router-link to="/login">
          已有账号？去登录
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
