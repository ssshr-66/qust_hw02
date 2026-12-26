<script setup>
import { computed, onMounted, ref } from 'vue'
import { api, getSession } from '../api'

const session = getSession()
const isAdmin = computed(() => session?.user?.role === 'ADMIN')
const rows = ref([])
const loading = ref(true)
const error = ref('')

function statusLabel(status) {
  return ({ PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成' })[status] || status
}

onMounted(async () => {
  try {
    rows.value = await api(isAdmin.value ? '/admin/applications' : '/me/applications')
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section>
    <div class="page-heading">
      <div>
        <span class="eyebrow">{{ isAdmin ? 'Applications' : 'Your activity' }}</span>
        <h1>{{ isAdmin ? '申请管理' : '我的申请' }}</h1>
        <p class="subhead">{{ isAdmin ? '查看申请、沟通并更新处理进度。' : '查看兼职申请状态，进入沟通详情。' }}</p>
      </div>
      <RouterLink v-if="isAdmin" class="button button-outline" to="/admin/jobs">管理兼职</RouterLink>
      <RouterLink v-else class="button button-outline" to="/jobs">继续找兼职</RouterLink>
    </div>
    <div v-if="error" class="alert alert-error">{{ error }}</div>
    <div v-else-if="loading" class="loading">正在加载申请…</div>
    <div v-else-if="rows.length" class="list-stack">
      <article v-for="row in rows" :key="row.id" class="list-row">
        <div>
          <h3>{{ row.jobTitle }}</h3>
          <p v-if="isAdmin">学生：{{ row.studentName }} · </p>
          <p>申请时间：{{ new Date(row.appliedAt).toLocaleString() }}</p>
        </div>
        <div class="row-actions">
          <span class="status-pill" :class="`status-${row.status.toLowerCase()}`">{{ statusLabel(row.status) }}</span>
          <RouterLink class="button button-small" :to="`/applications/${row.id}`">{{ isAdmin ? '查看与沟通' : '查看进度' }}</RouterLink>
        </div>
      </article>
    </div>
    <div v-else class="card empty-state">{{ isAdmin ? '目前还没有申请。' : '你还没有申请兼职。' }}</div>
  </section>
</template>
