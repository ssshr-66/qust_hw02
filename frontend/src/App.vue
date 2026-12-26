<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { clearSession, getSession } from './api'

const router = useRouter()
const session = ref(getSession())
const roleLabel = computed(() => session.value?.user?.role === 'ADMIN' ? '管理员' : '学生')

watch(() => router.currentRoute.value.fullPath, () => {
  session.value = getSession()
})

function logout() {
  clearSession()
  router.push('/login')
}
</script>

<template>
  <div class="site-shell">
    <header class="topbar">
      <RouterLink class="brand" to="/jobs">
        <span class="brand-mark">兼</span>
        <span>校园兼职</span>
      </RouterLink>
      <nav class="topnav" aria-label="主导航">
        <RouterLink to="/jobs">兼职列表</RouterLink>
        <RouterLink v-if="session?.user?.role === 'STUDENT'" to="/my/applications">我的申请</RouterLink>
        <RouterLink v-if="session?.user?.role === 'ADMIN'" to="/admin/jobs">兼职管理</RouterLink>
        <RouterLink v-if="session?.user?.role === 'ADMIN'" to="/admin/applications">申请管理</RouterLink>
        <RouterLink v-if="session?.user?.role === 'ADMIN'" to="/admin/feedback">评价反馈</RouterLink>
      </nav>
      <div class="account-area">
        <template v-if="session?.user">
          <span class="account-name">{{ session.user.displayName }} · {{ roleLabel }}</span>
          <button class="button button-quiet button-small" @click="logout">退出</button>
        </template>
        <template v-else>
          <RouterLink class="button button-small" to="/login">登录</RouterLink>
        </template>
      </div>
    </header>
    <main class="page-wrap">
      <RouterView />
    </main>
    <footer class="site-footer">校园兼职信息平台</footer>
  </div>
</template>
