export function unwrapApiResponse(payload) {
  if (!payload || typeof payload !== 'object') {
    throw new Error('响应为空')
  }
  if (payload.code && payload.code !== 'SUCCESS') {
    throw new Error(payload.message || '请求失败')
  }
  return payload.data
}

export function unwrapTenantPayload(payload) {
  const data = unwrapApiResponse(payload)
  if (data && Object.prototype.hasOwnProperty.call(data, 'tenant') && Object.prototype.hasOwnProperty.call(data, 'data')) {
    return data
  }
  return { tenant: null, data }
}
