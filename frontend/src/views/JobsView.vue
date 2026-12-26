<script setup>
import { onMounted, ref } from 'vue'
import { api, getSession } from '../api'

const jobs = ref([])
const loading = ref(true)
const error = ref('')
const session = getSession()

onMounted(async () => {
  try {
    jobs.value = await api('/jobs')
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
        <span class="eyebrow">Find your next opportunity</span>
        <h1>校园兼职</h1>
        <p class="subhead">浏览平台发布的兼职信息，找到适合自己的机会。</p>
      </div>
      <RouterLink v-if="session?.user?.role === 'ADMIN'" class="button" to="/admin/jobs">管理兼职</RouterLink>
      <RouterLink v-else-if="session?.user?.role === 'STUDENT'" class="button button-outline" to="/my/applications">查看我的申请</RouterLink>
      <RouterLink v-else class="button button-outline" to="/login">登录后申请</RouterLink>
    </div>
    <div v-if="error" class="alert alert-error">{{ error }}</div>
    <div v-else-if="loading" class="loading">正在加载兼职信息…</div>
    <div v-else-if="jobs.length" class="job-grid">
      <article v-for="job in jobs" :key="job.id" class="job-card card">
        <span class="eyebrow">兼职机会</span>
        <h2>{{ job.title }}</h2>
        <p class="description">{{ job.description }}</p>
        <div class="job-meta"><span class="meta-pill">{{ job.location }}</span><span class="meta-pill">{{ job.workTime }}</span></div>
        <div class="card-bottom">
          <span class="pay">{{ job.payDescription }}</span>
          <RouterLink class="button button-small" :to="`/jobs/${job.id}`">查看详情</RouterLink>
        </div>
      </article>
    </div>
    <div v-else class="card empty-state">暂时还没有已发布的兼职。</div>
  </section>
</template>
