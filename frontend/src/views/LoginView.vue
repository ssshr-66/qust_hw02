<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, setSession } from '../api'

const router = useRouter()
const route = useRoute()
const username = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)

async function submit() {
  error.value = ''
  busy.value = true
  try {
    const session = await api('/auth/login', { method: 'POST', body: { username: username.value, password: password.value } })
    setSession(session)
    const target = route.query.next?.toString()
    router.push(target || (session.user.role === 'ADMIN' ? '/admin/jobs' : '/jobs'))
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
      <span class="eyebrow">Campus jobs</span>
      <h1>欢迎回来</h1>
      <p class="subhead">登录后继续查看兼职和申请进度。</p>
      <div v-if="error" class="alert alert-error">{{ error }}</div>
      <form class="form-grid" @submit.prevent="submit">
        <div class="field"><label for="username">用户名</label><input id="username" v-model.trim="username" autocomplete="username" required /></div>
        <div class="field"><label for="password">密码</label><input id="password" v-model="password" type="password" autocomplete="current-password" required /></div>
        <button class="button" :disabled="busy">{{ busy ? '登录中…' : '登录' }}</button>
      </form>
      <p class="auth-links">还没有学生账号？ <RouterLink to="/register">立即注册</RouterLink></p>
    </div>
  </section>
</template>
