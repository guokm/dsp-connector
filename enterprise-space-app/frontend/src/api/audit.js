import { getTenant } from './client'

export function getAuditEvents() {
  return getTenant('/audit-events')
}
