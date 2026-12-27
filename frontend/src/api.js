const SESSION_KEY = 'campus-jobs-session'

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
  } catch {
    return null
  }
}

export function setSession(session) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session))
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY)
}

export async function api(path, options = {}) {
  const session = getSession()
  const headers = { ...(options.headers || {}) }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'
  if (session?.token) headers.Authorization = `Bearer ${session.token}`

  const response = await fetch(`/api${path}`, {
    ...options,
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })
  if (!response.ok) {
    if (response.status === 401 && !['/auth/login', '/auth/register'].includes(path)) {
      clearSession()
      const currentPage = `${window.location.pathname}${window.location.search}`
      if (window.location.pathname !== '/login' && window.location.pathname !== '/register') {
        window.location.replace(`/login?next=${encodeURIComponent(currentPage)}`)
      }
      throw new Error('登录状态已失效，请重新登录')
    }
    let message = '请求失败，请稍后重试'
    if (response.status === 403) message = '当前账号没有权限访问此功能'
    try {
      const payload = await response.json()
      message = payload.detail || payload.message || message
    } catch {
      // Keep the simple fallback when the server returns no JSON body.
    }
    if (response.status === 409 && /^\/jobs\/\d+\/applications$/.test(path)) {
      message = '你已经申请过这个兼职，可在“我的申请”中查看进度。'
    }
    throw new Error(message)
  }
  if (response.status === 204) return null
  return response.json()
}
