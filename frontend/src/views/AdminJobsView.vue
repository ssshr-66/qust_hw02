<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const jobs = ref([])
const loading = ref(true)
const error = ref('')

function statusLabel(status) {
  return ({ DRAFT: '草稿/待发布', PUBLISHED: '已发布', OFFLINE: '已下架' })[status] || status
}

async function load() {
  loading.value = true
  try {
    jobs.value = await api('/admin/jobs')
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}

async function setStatus(job, status) {
  error.value = ''
  try {
    await api(`/admin/jobs/${job.id}/status`, { method: 'PATCH', body: { status } })
    await load()
  } catch (err) {
    error.value = err.message
  }
}

onMounted(load)
</script>

<template>
  <section>
    <div class="page-heading">
      <div><span class="eyebrow">Admin workspace</span><h1>兼职管理</h1><p class="subhead">录入岗位信息，审核后发布给学生查看。</p></div>
      <RouterLink class="button" to="/admin/jobs/new">＋ 新建兼职</RouterLink>
    </div>
    <div v-if="error" class="alert alert-error">{{ error }}</div>
    <div v-if="loading" class="loading">正在加载兼职…</div>
    <div v-else-if="jobs.length" class="list-stack">
      <article v-for="job in jobs" :key="job.id" class="list-row">
        <div><h3>{{ job.title }}</h3><p>{{ job.location }} · {{ job.workTime }} · {{ job.payDescription }}</p></div>
        <div class="row-actions">
          <span class="status-pill" :class="`status-${job.status.toLowerCase()}`">{{ statusLabel(job.status) }}</span>
          <RouterLink class="button button-small button-outline" :to="`/admin/jobs/${job.id}/edit`">编辑</RouterLink>
          <button v-if="job.status !== 'PUBLISHED'" class="button button-small" @click="setStatus(job, 'PUBLISHED')">审核发布</button>
          <button v-else class="button button-small button-danger" @click="setStatus(job, 'OFFLINE')">下架</button>
        </div>
      </article>
    </div>
    <div v-else class="card empty-state">还没有兼职信息，创建第一条岗位吧。</div>
  </section>
</template>
