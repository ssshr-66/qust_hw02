import { createRouter, createWebHistory } from 'vue-router'
import { getSession } from './api'
import LoginView from './views/LoginView.vue'
import RegisterView from './views/RegisterView.vue'
import JobsView from './views/JobsView.vue'
import JobDetailView from './views/JobDetailView.vue'
import ApplicationsView from './views/ApplicationsView.vue'
import ApplicationDetailView from './views/ApplicationDetailView.vue'
import AdminJobsView from './views/AdminJobsView.vue'
import AdminJobFormView from './views/AdminJobFormView.vue'
import AdminFeedbackView from './views/AdminFeedbackView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/jobs' },
    { path: '/login', component: LoginView, meta: { guest: true } },
    { path: '/register', component: RegisterView, meta: { guest: true } },
    { path: '/jobs', component: JobsView },
    { path: '/jobs/:id', component: JobDetailView },
    { path: '/my/applications', component: ApplicationsView, meta: { role: 'STUDENT' } },
    { path: '/applications/:id', component: ApplicationDetailView, meta: { auth: true } },
    { path: '/admin/jobs', component: AdminJobsView, meta: { role: 'ADMIN' } },
    { path: '/admin/jobs/new', component: AdminJobFormView, meta: { role: 'ADMIN' } },
    { path: '/admin/jobs/:id/edit', component: AdminJobFormView, meta: { role: 'ADMIN' } },
    { path: '/admin/applications', component: ApplicationsView, meta: { role: 'ADMIN' } },
    { path: '/admin/feedback', component: AdminFeedbackView, meta: { role: 'ADMIN' } },
  ],
})

router.beforeEach((to) => {
  const session = getSession()
  if (to.meta.guest && session?.user) {
    return session.user.role === 'ADMIN' ? '/admin/jobs' : '/jobs'
  }
  if ((to.meta.auth || to.meta.role) && !session?.token) {
    return { path: '/login', query: { next: to.fullPath } }
  }
  if (to.meta.role && session?.user?.role !== to.meta.role) {
    return session?.user?.role === 'ADMIN' ? '/admin/jobs' : '/jobs'
  }
})

export default router
