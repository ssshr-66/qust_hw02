<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'

const route = useRoute()
const router = useRouter()
const isEdit = computed(() => Boolean(route.params.id))
const form = reactive({ title: '', description: '', location: '', workTime: '', payDescription: '' })
const loading = ref(false)
const busy = ref(false)
const error = ref('')

onMounted(async () => {
  if (!isEdit.value) return
  loading.value = true
  try {
    Object.assign(form, await api(`/jobs/${route.params.id}`))
  } catch (err) {
    try {
      const jobs = await api('/admin/jobs')
      const job = jobs.find((item) => item.id === Number(route.params.id))
      if (!job) throw err
      Object.assign(form, job)
    } catch {
      error.value = err.message
    }
  } finally {
    loading.value = false
  }
})

async function save(publish = false) {
  error.value = ''
  busy.value = true
  try {
    let job
    if (isEdit.value) {
      job = await api(`/admin/jobs/${route.params.id}`, { method: 'PUT', body: form })
    } else {
      job = await api('/admin/jobs', { method: 'POST', body: form })
    }
    if (publish) {
      await api(`/admin/jobs/${job.id}/status`, { method: 'PATCH', body: { status: 'PUBLISHED' } })
    }
    router.push('/admin/jobs')
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section>
    <RouterLink class="inline-link" to="/admin/jobs">← 返回兼职管理</RouterLink>
    <div v-if="loading" class="loading">正在读取兼职信息…</div>
    <div v-else class="form-card card">
      <span class="eyebrow">Job information</span>
      <h1>{{ isEdit ? '编辑兼职' : '新建兼职' }}</h1>
      <p class="subhead">填写学生需要了解的基本信息。保存后可以继续审核发布。</p>
      <div v-if="error" class="alert alert-error">{{ error }}</div>
      <form class="form-grid" @submit.prevent="save(false)">
        <div class="field"><label for="title">兼职名称</label><input id="title" v-model.trim="form.title" maxlength="160" required /></div>
        <div class="field"><label for="description">工作内容及要求</label><textarea id="description" v-model.trim="form.description" maxlength="10000" required></textarea></div>
        <div class="field"><label for="location">工作地点</label><input id="location" v-model.trim="form.location" maxlength="160" required /></div>
        <div class="field"><label for="workTime">工作时间</label><input id="workTime" v-model.trim="form.workTime" maxlength="160" required placeholder="例如：周末 9:00–17:00" /></div>
        <div class="field"><label for="payDescription">薪酬说明</label><input id="payDescription" v-model.trim="form.payDescription" maxlength="160" required placeholder="例如：25 元/小时" /></div>
        <div class="form-actions">
          <button type="submit" class="button button-outline" :disabled="busy">保存草稿</button>
          <button type="button" class="button" :disabled="busy" @click="save(true)">{{ busy ? '保存中…' : '保存并发布' }}</button>
        </div>
      </form>
    </div>
  </section>
</template>
