import { defineStore } from 'pinia'

const STORAGE_KEY = 'enterprise-space-session'

function readPersistedSession() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function persistSession(state) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch {
    // Ignore local persistence failures in prototype mode.
  }
}

export const useSessionStore = defineStore('enterprise-session', {
  state: () => ({
    // Persist tenant and identity so page refreshes keep the user in the same collaboration context.
    tenantCode: readPersistedSession()?.tenantCode || 'tenant-hq',
    tenantName: readPersistedSession()?.tenantName || '集团总部',
    displayName: readPersistedSession()?.displayName || '未登录',
    identityType: readPersistedSession()?.identityType || 'GUEST',
    providerCode: readPersistedSession()?.providerCode || 'tenant-hq-oidc',
    accessToken: readPersistedSession()?.accessToken || '',
    roles: readPersistedSession()?.roles || [],
    landingPage: readPersistedSession()?.landingPage || '/dashboard',
    expiresAt: readPersistedSession()?.expiresAt || '',
  }),
  actions: {
    setTenantContext(tenant) {
      if (!tenant) return
      this.tenantCode = tenant.tenantCode || this.tenantCode
      this.tenantName = tenant.tenantName || this.tenantName
      persistSession(this.$state)
    },
    setLoginSession(payload) {
      // Login switches both the visible user identity and the tenant scope used by subsequent API calls.
      this.displayName = payload.displayName
      this.identityType = payload.identityType
      this.tenantCode = payload.tenantCode
      this.tenantName = payload.tenantName || this.tenantName
      this.providerCode = payload.providerCode || this.providerCode
      this.accessToken = payload.accessToken || ''
      this.roles = payload.roles || []
      this.landingPage = payload.landingPage || '/dashboard'
      this.expiresAt = payload.expiresAt || ''
      persistSession(this.$state)
    },
    clearSession() {
      this.displayName = '未登录'
      this.identityType = 'GUEST'
      this.providerCode = 'tenant-hq-oidc'
      this.accessToken = ''
      this.roles = []
      this.landingPage = '/dashboard'
      this.expiresAt = ''
      persistSession(this.$state)
    },
  },
})
