<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const feedback = ref([])
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  try {
    feedback.value = await api('/admin/feedback')
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section>
    <div class="page-heading"><div><span class="eyebrow">Student feedback</span><h1>评价与反馈</h1><p class="subhead">查看学生对已完成兼职的评分和文字反馈。</p></div></div>
    <div v-if="error" class="alert alert-error">{{ error }}</div>
    <div v-else-if="loading" class="loading">正在加载评价…</div>
    <div v-else-if="feedback.length" class="card panel table-wrap">
      <table class="simple-table">
        <thead><tr><th>兼职</th><th>学生</th><th>评分</th><th>反馈内容</th><th>提交时间</th></tr></thead>
        <tbody>
          <tr v-for="item in feedback" :key="item.id">
            <td>{{ item.jobTitle }}</td>
            <td>{{ item.studentName }}</td>
            <td><span class="stars">{{ '★'.repeat(item.rating) }}{{ '☆'.repeat(5 - item.rating) }}</span></td>
            <td class="review-content">{{ item.content }}</td>
            <td>{{ new Date(item.createdAt).toLocaleString() }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-else class="card empty-state">目前还没有评价反馈。</div>
  </section>
</template>
