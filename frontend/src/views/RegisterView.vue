<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, setSession } from '../api'

const router = useRouter()
const username = ref('')
const displayName = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)

async function submit() {
  error.value = ''
  busy.value = true
  try {
    const session = await api('/auth/register', {
      method: 'POST',
      body: { username: username.value, displayName: displayName.value, password: password.value },
    })
    setSession(session)
    router.push('/jobs')
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="auth-wrap">
    <div class="auth-card card">
      <span class="eyebrow">Student account</span>
      <h1>创建学生账号</h1>
      <p class="subhead">注册后可以申请兼职并跟踪处理进度。</p>
      <div v-if="error" class="alert alert-error">{{ error }}</div>
      <form class="form-grid" @submit.prevent="submit">
        <div class="field"><label for="username">用户名</label><input id="username" v-model.trim="username" minlength="3" maxlength="80" autocomplete="username" required /></div>
        <div class="field"><label for="displayName">显示名称</label><input id="displayName" v-model.trim="displayName" maxlength="100" /></div>
        <div class="field"><label for="password">密码（至少 8 位）</label><input id="password" v-model="password" type="password" minlength="8" maxlength="100" autocomplete="new-password" required /></div>
        <button class="button" :disabled="busy">{{ busy ? '注册中…' : '注册并继续' }}</button>
      </form>
      <p class="auth-links">已经有账号？ <RouterLink to="/login">去登录</RouterLink></p>
    </div>
  </section>
</template>
