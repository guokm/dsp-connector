import { getTenant, post } from './client'

export function getAssets() {
  return getTenant('/assets')
}

export function publishAsset(payload) {
  return post('/assets/publish', payload)
}

export function getAssetReviews() {
  return getTenant('/assets/reviews')
}

export function approveAsset(assetCode, payload) {
  return post(`/assets/${assetCode}/approve`, payload)
}

export function rejectAsset(assetCode, payload) {
  return post(`/assets/${assetCode}/reject`, payload)
}

export function getTdsIntegrations() {
  return getTenant('/tds/integrations')
}
