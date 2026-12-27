<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, getSession } from '../api'

const route = useRoute()
const router = useRouter()
const job = ref(null)
const existingApplication = ref(null)
const error = ref('')
const busy = ref(false)
const session = getSession()

onMounted(async () => {
  try {
    const loadedJob = await api(`/jobs/${route.params.id}`)
    if (session?.user?.role === 'STUDENT') {
      const applications = await api('/me/applications')
      existingApplication.value = applications.find((application) => application.jobId === Number(route.params.id)) || null
    }
    job.value = loadedJob
  } catch (err) {
    error.value = err.message
  }
})

async function apply() {
  if (!session?.token) {
    router.push({ path: '/login', query: { next: route.fullPath } })
    return
  }
  busy.value = true
  error.value = ''
  try {
    const application = await api(`/jobs/${route.params.id}/applications`, { method: 'POST', body: {} })
    router.push(`/applications/${application.id}`)
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section>
    <RouterLink class="inline-link" to="/jobs">← 返回兼职列表</RouterLink>
    <div v-if="error && !job" class="alert alert-error" style="margin-top: 18px">{{ error }}</div>
    <div v-else-if="!job" class="loading">正在加载兼职详情…</div>
    <div v-else class="detail-layout" style="margin-top: 20px">
      <article class="detail-card card">
        <span class="eyebrow">兼职详情</span>
        <h1>{{ job.title }}</h1>
        <div class="detail-main">{{ job.description }}</div>
      </article>
      <aside class="detail-aside card">
        <div class="info-row"><span class="info-label">工作地点</span><span class="info-value">{{ job.location }}</span></div>
        <div class="info-row"><span class="info-label">工作时间</span><span class="info-value">{{ job.workTime }}</span></div>
        <div class="info-row"><span class="info-label">薪酬说明</span><span class="info-value">{{ job.payDescription }}</span></div>
        <p v-if="error" class="alert alert-error">{{ error }}</p>
        <div v-if="existingApplication" class="alert alert-success" style="margin-top: 18px">
          你已申请过这个兼职。
          <RouterLink :to="`/applications/${existingApplication.id}`">查看申请进度</RouterLink>
        </div>
        <button v-else-if="session?.user?.role !== 'ADMIN'" class="button" style="width:100%; margin-top: 20px" :disabled="busy" @click="apply">
          {{ busy ? '提交中…' : '申请这个兼职' }}
        </button>
        <RouterLink v-else class="button button-outline" style="width:100%; margin-top:20px" to="/admin/jobs">返回管理</RouterLink>
      </aside>
    </div>
  </section>
</template>
