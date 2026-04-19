import { getTenant } from './client'

export function getTenants() {
  return getTenant('/tenants')
}
