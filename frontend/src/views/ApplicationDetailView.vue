<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api, getSession } from '../api'

const route = useRoute()
const session = getSession()
const isAdmin = computed(() => session?.user?.role === 'ADMIN')
const application = ref(null)
const messages = ref([])
const messageText = ref('')
const rating = ref(5)
const feedbackText = ref('')
const feedbackSubmitted = ref(false)
const loading = ref(true)
const busy = ref(false)
const error = ref('')
const success = ref('')

function statusLabel(status) {
  return ({ PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成' })[status] || status
}

async function load() {
  try {
    const id = route.params.id
    application.value = await api(`/applications/${id}`)
    messages.value = await api(`/applications/${id}/messages`)
    feedbackSubmitted.value = Boolean(application.value.feedbackSubmitted)
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function sendMessage() {
  if (!messageText.value.trim()) return
  busy.value = true
  error.value = ''
  try {
    const message = await api(`/applications/${route.params.id}/messages`, {
      method: 'POST', body: { content: messageText.value.trim() },
    })
    messages.value.push(message)
    messageText.value = ''
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}

async function updateStatus(status) {
  busy.value = true
  error.value = ''
  try {
    application.value = await api(`/admin/applications/${route.params.id}/status`, { method: 'PATCH', body: { status } })
    success.value = '申请状态已更新。'
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}

async function submitFeedback() {
  busy.value = true
  error.value = ''
  try {
    await api(`/applications/${route.params.id}/feedback`, {
      method: 'POST', body: { rating: rating.value, content: feedbackText.value.trim() },
    })
    feedbackSubmitted.value = true
    success.value = '评价已提交，谢谢你的反馈。'
  } catch (err) {
    error.value = err.message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section>
    <RouterLink class="inline-link" :to="isAdmin ? '/admin/applications' : '/my/applications'">← 返回申请列表</RouterLink>
    <div v-if="loading" class="loading">正在加载申请详情…</div>
    <template v-else-if="application">
      <div class="page-heading" style="margin-top: 22px">
        <div>
          <span class="eyebrow">Application #{{ application.id }}</span>
          <h1>{{ application.jobTitle }}</h1>
          <p class="subhead">{{ isAdmin ? `学生：${application.studentName}` : '你已提交这份兼职申请。' }}</p>
        </div>
        <div class="row-actions">
          <span class="status-pill" :class="`status-${application.status.toLowerCase()}`">{{ statusLabel(application.status) }}</span>
          <template v-if="isAdmin">
            <button class="button button-small button-outline" :disabled="busy || application.status === 'PROCESSING'" @click="updateStatus('PROCESSING')">标记处理中</button>
            <button class="button button-small" :disabled="busy || application.status === 'COMPLETED'" @click="updateStatus('COMPLETED')">标记完成</button>
          </template>
        </div>
      </div>
      <div v-if="error" class="alert alert-error">{{ error }}</div>
      <div v-if="success" class="alert alert-success">{{ success }}</div>
      <section class="message-box card">
        <h2>申请沟通</h2>
        <div v-if="messages.length" class="message-list">
          <article v-for="message in messages" :key="message.id" class="message" :class="{ mine: message.senderId === session?.user?.id }">
            <div class="message-meta"><strong>{{ message.senderName }}</strong><span>{{ new Date(message.createdAt).toLocaleString() }}</span></div>
            <div class="message-content">{{ message.content }}</div>
          </article>
        </div>
        <div v-else class="empty-state" style="padding: 28px 10px">还没有消息，可以发送第一条沟通信息。</div>
        <form class="message-form" @submit.prevent="sendMessage">
          <textarea v-model="messageText" maxlength="2000" placeholder="输入消息…" aria-label="消息内容"></textarea>
          <button class="button" :disabled="busy || !messageText.trim()">发送</button>
        </form>
      </section>
      <section v-if="!isAdmin && application.status === 'COMPLETED'" class="panel card" style="margin-top: 18px">
        <h2>评价与反馈</h2>
        <div v-if="feedbackSubmitted" class="alert alert-success">你已提交评价，感谢反馈。</div>
        <form v-else class="form-grid" @submit.prevent="submitFeedback">
          <div class="field"><label>兼职体验评分</label><div class="rating"><button v-for="star in 5" :key="star" type="button" :class="{ selected: star <= rating }" :aria-label="`${star} 分`" @click="rating = star">★</button></div></div>
          <div class="field"><label for="feedback">文字反馈</label><textarea id="feedback" v-model="feedbackText" maxlength="2000" required placeholder="分享一下这次兼职体验…"></textarea></div>
          <button class="button" :disabled="busy">提交评价</button>
        </form>
      </section>
    </template>
    <div v-else-if="error" class="alert alert-error" style="margin-top: 18px">{{ error }}</div>
  </section>
</template>
