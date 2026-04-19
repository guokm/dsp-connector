import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '../stores/session'
import { unwrapApiResponse, unwrapTenantPayload } from '../utils/response'

const client = axios.create({
  baseURL: import.meta.env.VITE_ENTERPRISE_API_BASE || 'http://localhost:8095/api',
  timeout: 8000,
})

client.interceptors.request.use((config) => {
  // Every request carries both the tenant scope and the current access token so backend can enforce tenant-aware authorization.
  const sessionStore = useSessionStore()
  config.headers['X-Tenant-Code'] = sessionStore.tenantCode || 'tenant-hq'
  if (sessionStore.accessToken) {
    config.headers.Authorization = `Bearer ${sessionStore.accessToken}`
  }
  return config
})

client.interceptors.response.use(
  (response) => response,
  (error) => {
    const message = error?.response?.data?.message || error.message || '请求失败'
    ElMessage.error(message)
    return Promise.reject(error)
  },
)

export async function get(url, config) {
  const { data } = await client.get(url, config)
  return unwrapApiResponse(data)
}

export async function getTenant(url, config) {
  const { data } = await client.get(url, config)
  return unwrapTenantPayload(data)
}

export async function post(url, payload, config) {
  const { data } = await client.post(url, payload, config)
  return unwrapApiResponse(data)
}

export async function postTenant(url, payload, config) {
  const { data } = await client.post(url, payload, config)
  return unwrapTenantPayload(data)
}
