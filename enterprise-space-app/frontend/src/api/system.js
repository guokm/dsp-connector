import { get } from './client'

export function getOverview() {
  return get('/overview')
}

export function getFunctionalChecks() {
  return get('/functional-checks')
}
