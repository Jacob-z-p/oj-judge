<!--
  个人中心：展示资料，修改昵称简介与密码。
  @author jacobzp
-->
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { fetchCurrentUser } from '../api/auth'
import { resolveErrorMessage } from '../api/error'
import { changeMyPassword, updateMyProfile } from '../api/user'
import {
  BIO_RULE_MESSAGE,
  isValidBio,
  isValidNickname,
  isValidPassword,
  NICKNAME_RULE_MESSAGE,
  PASSWORD_RULE_MESSAGE,
} from '../auth/validation'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const loading = ref(true)
const profileFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = reactive({
  nickname: '',
  bio: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
})

const profileRules: FormRules<typeof profileForm> = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!isValidNickname(value)) {
          callback(new Error(NICKNAME_RULE_MESSAGE))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  bio: [
    {
      validator: (_rule, value: string, callback) => {
        if (!isValidBio(value ?? '')) {
          callback(new Error(BIO_RULE_MESSAGE))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

const passwordRules: FormRules<typeof passwordForm> = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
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

function fillProfileForm() {
  profileForm.nickname = auth.user?.nickname ?? ''
  profileForm.bio = auth.user?.bio ?? ''
}

async function loadProfile() {
  loading.value = true
  try {
    const me = await fetchCurrentUser()
    auth.setUser(me)
    fillProfileForm()
  } catch (error) {
    fillProfileForm()
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function onSaveProfile() {
  const valid = await profileFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  savingProfile.value = true
  try {
    const me = await updateMyProfile({
      nickname: profileForm.nickname,
      bio: profileForm.bio,
    })
    auth.setUser(me)
    fillProfileForm()
    ElMessage.success('资料已保存')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    savingProfile.value = false
  }
}

async function onChangePassword() {
  const valid = await passwordFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  savingPassword.value = true
  try {
    await changeMyPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    ElMessage.success('密码已修改')
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error))
  } finally {
    savingPassword.value = false
  }
}

onMounted(() => {
  void loadProfile()
})
</script>

<template>
  <section class="profile">
    <h1>个人中心</h1>
    <el-skeleton
      v-if="loading"
      animated
      :rows="6"
    />
    <template v-else>
      <el-descriptions
        :column="1"
        border
        class="summary"
      >
        <el-descriptions-item label="用户名">
          {{ auth.user?.username }}
        </el-descriptions-item>
        <el-descriptions-item label="昵称">
          {{ auth.user?.nickname }}
        </el-descriptions-item>
        <el-descriptions-item label="简介">
          {{ auth.user?.bio || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="通过题数">
          {{ auth.user?.solvedCount ?? 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="提交数">
          {{ auth.user?.submitCount ?? 0 }}
        </el-descriptions-item>
      </el-descriptions>

      <h2>修改资料</h2>
      <el-form
        ref="profileFormRef"
        :model="profileForm"
        :rules="profileRules"
        label-width="80px"
      >
        <el-form-item
          label="昵称"
          prop="nickname"
        >
          <el-input
            v-model="profileForm.nickname"
            maxlength="32"
          />
        </el-form-item>
        <el-form-item
          label="简介"
          prop="bio"
        >
          <el-input
            v-model="profileForm.bio"
            type="textarea"
            maxlength="256"
            show-word-limit
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="savingProfile"
            @click="onSaveProfile"
          >
            保存资料
          </el-button>
        </el-form-item>
      </el-form>

      <h2>修改密码</h2>
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-width="80px"
      >
        <el-form-item
          label="原密码"
          prop="oldPassword"
        >
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>
        <el-form-item
          label="新密码"
          prop="newPassword"
        >
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="savingPassword"
            @click="onChangePassword"
          >
            修改密码
          </el-button>
        </el-form-item>
      </el-form>
    </template>
  </section>
</template>

<style scoped>
.profile {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

h1,
h2 {
  margin: 0;
}

h1 {
  font-size: 24px;
}

h2 {
  font-size: 18px;
}

.summary {
  background: #fff;
}
</style>
