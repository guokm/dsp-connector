import { getTenant, post } from './client'

export function getAccessRequests() {
  return getTenant('/access-requests')
}

export function createAccessRequest(payload) {
  return post('/access-requests', payload)
}
