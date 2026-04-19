import { get, post } from './client'

export function login(payload) {
  return post('/auth/login', payload)
}

export function getIdentityProviders() {
  return get('/identity/providers')
}

export function getIdentityStatus() {
  return get('/identity/status')
}

export function saveIdentityProvider(payload) {
  return post('/identity/providers/save', payload)
}
