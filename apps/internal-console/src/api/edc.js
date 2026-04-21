import axios from 'axios'
const PROVIDER_MANAGEMENT_BASE = import.meta.env.VITE_PROVIDER_EDC_API || import.meta.env.VITE_EDC_API || '/api/provider/management'
const CONSUMER_MANAGEMENT_BASE = import.meta.env.VITE_CONSUMER_EDC_API || '/api/consumer/management'
const API_KEY = import.meta.env.VITE_EDC_API_KEY || 'password'
const MANAGEMENT_CONTEXT = import.meta.env.VITE_EDC_MGMT_CONTEXT || 'https://w3id.org/edc/connector/management/v2'
const DSP_PROTOCOL = import.meta.env.VITE_DSP_PROTOCOL || 'dataspace-protocol-http:2025-1'
const PROVIDER_PARTICIPANT_ID = import.meta.env.VITE_PROVIDER_PARTICIPANT_ID || 'tds-provider-participant'
const DEFAULT_PROVIDER_DSP_ADDRESS = import.meta.env.VITE_PROVIDER_DSP_ADDRESS || 'http://tds-edc-connector:8183/api/protocol/2025-1'
const DEFAULT_CONSUMER_CALLBACK = import.meta.env.VITE_CONSUMER_DSP_CALLBACK || 'http://tds-edc-consumer:8183/api/protocol/2025-1'

// 控制台同时编排 Provider 和 Consumer 两个 Connector：
// - Provider：资产、策略、模板、钱包、治理查询
// - Consumer：目录、谈判、传输执行
function createManagementClient(baseURL) {
  return axios.create({
    baseURL,
    timeout: 15000,
    headers: {
      'Content-Type': 'application/json',
      'x-api-key': API_KEY,
    },
  })
}

const providerHttp = createManagementClient(PROVIDER_MANAGEMENT_BASE)
const consumerHttp = createManagementClient(CONSUMER_MANAGEMENT_BASE)

function normalizeCollection(data) {
  if (Array.isArray(data)) return data
  if (!data || typeof data !== 'object') return []

  const candidates = [
    data.content,
    data.items,
    data.results,
    data['@graph'],
    data['dcat:dataset'],
    data.policyDefinitions,
    data.contractDefinitions,
    data.negotiations,
    data.transfers,
  ]

  for (const candidate of candidates) {
    if (Array.isArray(candidate)) return candidate
  }

  return []
}

function requestPayload(offset = 0, limit = 50, extra = {}) {
  return {
    '@context': { edc: 'https://w3id.org/edc/v0.0.1/ns/' },
    offset,
    limit,
    ...extra,
  }
}

function extractError(error) {
  const data = error?.response?.data
  if (Array.isArray(data)) {
    return data
      .map((item) => item?.message || item?.detail || item?.error)
      .filter(Boolean)
      .join('；') || error?.message || '请求失败'
  }

  return (
    data?.error ||
    data?.message ||
    data?.detail ||
    error?.message ||
    '请求失败'
  )
}

async function postCollection(client, path, payload) {
  const response = await client.post(path, payload)
  return normalizeCollection(response.data)
}

async function postPagedCollection(client, path, offset = 0, limit = 10, extra = {}) {
  const normalizedOffset = Math.max(0, Number(offset) || 0)
  const normalizedLimit = Math.max(1, Number(limit) || 10)
  const response = await client.post(path, requestPayload(normalizedOffset, normalizedLimit + 1, extra))
  const items = normalizeCollection(response.data)
  const hasNext = items.length > normalizedLimit

  return {
    offset: normalizedOffset,
    limit: normalizedLimit,
    count: Math.min(items.length, normalizedLimit),
    hasNext,
    items: hasNext ? items.slice(0, normalizedLimit) : items,
  }
}

function buildConstraint(leftOperand, value, operator = 'odrl:eq') {
  if (!value) return null
  return {
    'odrl:leftOperand': { '@id': `edc:${leftOperand}` },
    'odrl:operator': { '@id': operator },
    'odrl:rightOperand': { '@value': value },
  }
}

function parseDelimitedValues(value) {
  if (Array.isArray(value)) {
    return value.map((item) => `${item}`.trim()).filter(Boolean)
  }

  if (!value) {
    return []
  }

  return `${value}`
    .split(/[\n,]+/g)
    .map((item) => item.trim())
    .filter(Boolean)
}

function buildPermission(constraints = []) {
  const permission = {
    'odrl:action': { 'odrl:type': 'use' },
  }

  if (constraints.length) {
    permission['odrl:constraint'] = constraints
  }

  return permission
}

function sanitizeIdSegment(value, fallback) {
  const normalized = `${value}`
    .trim()
    .replace(/[^A-Za-z0-9._-]+/g, '-')
    .replace(/^-+|-+$/g, '')

  return normalized || fallback
}

export function buildPolicyDefinitionPayload({
  id,
  permissions,
  purpose,
  region,
  consumerDid,
  identityFieldName,
  identityFieldValue,
  validFrom,
  validUntil,
}) {
  const baseConstraints = [
    buildConstraint('purpose', purpose),
    buildConstraint('region', region),
    buildConstraint(
      'identityField',
      identityFieldName && identityFieldValue ? `${identityFieldName.trim()}=${identityFieldValue.trim()}` : '',
    ),
    buildConstraint('validFrom', validFrom, 'odrl:gteq'),
    buildConstraint('validUntil', validUntil, 'odrl:lteq'),
  ].filter(Boolean)

  const consumerDids = parseDelimitedValues(consumerDid)

  const resolvedPermissions = permissions?.length
    ? permissions
    : consumerDids.length
      ? consumerDids.map((did) => buildPermission([
          ...baseConstraints,
          buildConstraint('consumerDid', did),
        ].filter(Boolean)))
      : baseConstraints.length
        ? [buildPermission(baseConstraints)]
        : []

  return {
    '@context': {
      edc: 'https://w3id.org/edc/v0.0.1/ns/',
      odrl: 'http://www.w3.org/ns/odrl/2/',
    },
    '@id': id,
    policy: {
      '@type': 'odrl:Set',
      'odrl:permission': resolvedPermissions,
    },
  }
}

export function buildContractDefinitionPayload({
  id,
  accessPolicyId,
  contractPolicyId,
  assetId,
}) {
  const assetIds = parseDelimitedValues(assetId)

  return assetIds.map((currentAssetId, index) => ({
    '@context': { edc: 'https://w3id.org/edc/v0.0.1/ns/' },
    '@id': assetIds.length > 1 ? `${id}-${sanitizeIdSegment(currentAssetId, `asset-${index + 1}`)}` : id,
    accessPolicyId,
    contractPolicyId,
    assetsSelector: [
      {
        operandLeft: 'https://w3id.org/edc/v0.0.1/ns/id',
        operator: '=',
        operandRight: currentAssetId,
      },
    ],
  }))
}

export function buildWarehouseAssetPayload({
  id,
  name,
  description,
  queryTemplateId,
  queryParams,
  nodeDid,
  connectorId,
  connectorName,
  rewardNodeAddress,
  rewardNodeDid,
  publisherUserId,
  publisherOrgId,
  ownerDeptId,
  fileName,
  mediaType = 'text/csv',
}) {
  const dataAddress = {
    type: 'GroupWarehouse',
    queryTemplateId,
    queryParams,
    nodeDid,
  }

  if (connectorId) dataAddress.connectorId = connectorId
  if (connectorName) dataAddress.connectorName = connectorName
  if (rewardNodeAddress) dataAddress.rewardNodeAddress = rewardNodeAddress
  if (rewardNodeDid) dataAddress.rewardNodeDid = rewardNodeDid
  if (publisherUserId) dataAddress.publisherUserId = publisherUserId
  if (publisherOrgId) dataAddress.publisherOrgId = publisherOrgId
  if (ownerDeptId) dataAddress.ownerDeptId = ownerDeptId
  if (fileName) dataAddress.fileName = fileName
  if (mediaType) dataAddress.mediaType = mediaType

  return {
    '@context': { edc: 'https://w3id.org/edc/v0.0.1/ns/' },
    '@id': id,
    properties: {
      name: name || id,
      description: description || '',
      contenttype: mediaType,
      version: '1.0',
      connectorId: connectorId || '',
      connectorName: connectorName || '',
      publisherUserId: publisherUserId || '',
      publisherOrgId: publisherOrgId || '',
      ownerDeptId: ownerDeptId || '',
    },
    dataAddress,
  }
}

export function buildTransferRequestPayload({
  assetId,
  contractId,
  connectorAddress,
  destinationUrl,
  requesterUserId,
  requesterOrgId,
  approvalTicket,
  usagePurpose,
}) {
  return {
    '@context': { edc: 'https://w3id.org/edc/v0.0.1/ns/' },
    '@type': 'TransferRequest',
    assetId,
    contractId,
    connectorAddress,
    protocol: DSP_PROTOCOL,
    transferType: 'HttpData-PUSH',
    dataDestination: {
      type: 'HttpData',
      baseUrl: destinationUrl,
    },
    privateProperties: {
      'tds.business.requesterUserId': requesterUserId || '',
      'tds.business.requesterOrgId': requesterOrgId || '',
      'tds.business.approvalTicket': approvalTicket || '',
      'tds.business.usagePurpose': usagePurpose || '',
    },
  }
}

export async function listAssets(offset = 0, limit = 50) {
  return postCollection(providerHttp, '/v3/assets/request', requestPayload(offset, limit))
}

export async function listAssetsPage(offset = 0, limit = 10) {
  return postPagedCollection(providerHttp, '/v3/assets/request', offset, limit)
}

export async function getAsset(id) {
  const response = await providerHttp.get(`/v3/assets/${id}`)
  return response.data
}

export async function createAsset(payload) {
  const response = await providerHttp.post('/v3/assets', payload)
  return response.data
}

export async function deleteAsset(id) {
  await providerHttp.delete(`/v3/assets/${id}`)
}

export async function listPolicies(offset = 0, limit = 50) {
  return postCollection(providerHttp, '/v3/policydefinitions/request', requestPayload(offset, limit))
}

export async function listPoliciesPage(offset = 0, limit = 10) {
  return postPagedCollection(providerHttp, '/v3/policydefinitions/request', offset, limit)
}

export async function createPolicy(payload) {
  const response = await providerHttp.post('/v3/policydefinitions', payload)
  return response.data
}

export async function listContractDefs(offset = 0, limit = 50) {
  return postCollection(providerHttp, '/v3/contractdefinitions/request', requestPayload(offset, limit))
}

export async function listContractDefsPage(offset = 0, limit = 10) {
  return postPagedCollection(providerHttp, '/v3/contractdefinitions/request', offset, limit)
}

export async function createContractDef(payload) {
  const response = await providerHttp.post('/v3/contractdefinitions', payload)
  return response.data
}

export async function listNegotiations(offset = 0, limit = 50) {
  return postCollection(consumerHttp, '/v3/contractnegotiations/request', requestPayload(offset, limit))
}

export async function listNegotiationsPage(offset = 0, limit = 10) {
  return postPagedCollection(consumerHttp, '/v3/contractnegotiations/request', offset, limit)
}

export async function getNegotiation(id) {
  const response = await consumerHttp.get(`/v3/contractnegotiations/${id}`)
  return response.data
}

export async function initiateNegotiation(counterPartyAddress, offerId, permissions = [], options = {}) {
  const providerId = options.providerId || PROVIDER_PARTICIPANT_ID
  const callbackUrl = options.callbackUrl || DEFAULT_CONSUMER_CALLBACK
  const policy = {
    '@id': offerId,
    '@type': 'Offer',
    assigner: providerId,
    permission: permissions,
    prohibition: [],
    obligation: [],
  }

  if (options.assetId) {
    policy.target = options.assetId
  }

  const response = await consumerHttp.post('/v3/contractnegotiations', {
    '@context': [MANAGEMENT_CONTEXT],
    '@type': 'ContractRequest',
    counterPartyAddress,
    providerId,
    protocol: DSP_PROTOCOL,
    callbackAddresses: callbackUrl ? [
      {
        '@type': 'CallbackAddress',
        transactional: true,
        uri: callbackUrl,
        events: [],
      },
    ] : [],
    policy,
  })
  return response.data
}

export async function listTransfers(offset = 0, limit = 50) {
  return postCollection(consumerHttp, '/v3/transferprocesses/request', requestPayload(offset, limit))
}

export async function listTransfersPage(offset = 0, limit = 10) {
  return postPagedCollection(consumerHttp, '/v3/transferprocesses/request', offset, limit)
}

export async function getTransfer(id) {
  const response = await consumerHttp.get(`/v3/transferprocesses/${id}`)
  return response.data
}

export async function initiateTransfer(payload) {
  const response = await consumerHttp.post('/v3/transferprocesses', payload)
  return response.data
}

export async function fetchCatalog(counterPartyAddress, options = {}) {
  const response = await consumerHttp.post('/v3/catalog/request', {
    '@context': [MANAGEMENT_CONTEXT],
    '@type': 'CatalogRequest',
    counterPartyAddress,
    counterPartyId: options.counterPartyId || PROVIDER_PARTICIPANT_ID,
    protocol: DSP_PROTOCOL,
    querySpec: {
      '@type': 'QuerySpec',
      offset: 0,
      limit: 50,
      ...(options.querySpec || {}),
    },
  })
  return response.data
}

export {
  DEFAULT_PROVIDER_DSP_ADDRESS,
  DEFAULT_CONSUMER_CALLBACK,
  DSP_PROTOCOL,
  PROVIDER_PARTICIPANT_ID,
}

export async function healthCheck() {
  try {
    const response = await providerHttp.get('/tds/status')
    return response.data
  } catch (error) {
    throw new Error(extractError(error))
  }
}

export async function getProviderTdsStatus() {
  const response = await providerHttp.get('/tds/status')
  return response.data
}

export async function getConsumerTdsStatus() {
  const response = await consumerHttp.get('/tds/status')
  return response.data
}

export async function getTdsStatus() {
  return getProviderTdsStatus()
}

export async function getTdsPersistence() {
  const response = await providerHttp.get('/tds/persistence')
  return response.data
}

export async function getTdsDid(did) {
  const response = await providerHttp.get(`/tds/dids/${encodeURIComponent(did)}`)
  return response.data
}

export async function listTdsNodes(params = {}) {
  const response = await providerHttp.get('/tds/nodes', { params })
  return response.data
}

export async function discoverTdsNode(payloadOrDid) {
  const payload = typeof payloadOrDid === 'string'
    ? { did: payloadOrDid }
    : payloadOrDid
  const response = await providerHttp.post('/tds/nodes/discover', payload)
  return response.data
}

export async function syncTdsNodes(payload = {}) {
  const response = await providerHttp.post('/tds/nodes/sync', payload)
  return response.data
}

export async function getTdsContract(contractId) {
  const response = await providerHttp.get(`/tds/contracts/${encodeURIComponent(contractId)}`)
  return response.data
}

export async function getTdsTransfer(transferId) {
  const response = await providerHttp.get(`/tds/transfers/${encodeURIComponent(transferId)}`)
  return response.data
}

export async function recordTransferBusinessContext(payload) {
  const response = await providerHttp.post('/tds/business/transfers', payload)
  return response.data
}

export async function getTdsBusinessTransfer(transferId) {
  const response = await providerHttp.get(`/tds/business/transfers/${encodeURIComponent(transferId)}`)
  return response.data
}

async function listExchangeEvents(client, params = {}) {
  const response = await client.get('/tds/exchange-events', { params })
  return response.data
}

export async function listProviderExchangeEvents(params = {}) {
  return listExchangeEvents(providerHttp, params)
}

export async function listConsumerExchangeEvents(params = {}) {
  return listExchangeEvents(consumerHttp, params)
}

export async function getProviderExchangeEvent(eventId) {
  const response = await providerHttp.get(`/tds/exchange-events/${encodeURIComponent(eventId)}`)
  return response.data
}

export async function getConsumerExchangeEvent(eventId) {
  const response = await consumerHttp.get(`/tds/exchange-events/${encodeURIComponent(eventId)}`)
  return response.data
}

export async function listTdsBusinessSettlements(params = {}) {
  const response = await providerHttp.get('/tds/business/settlements', { params })
  return response.data
}

export async function listTdsTokens(params = {}) {
  const response = await providerHttp.get('/tds/tokens', {
    params,
  })
  return response.data
}

export async function getTdsToken(nodeAddress) {
  const response = await providerHttp.get(`/tds/tokens/${encodeURIComponent(nodeAddress)}`)
  return response.data
}

export async function getPolicyTemplate(params = {}) {
  const response = await providerHttp.get('/tds/templates/policy', { params })
  return response.data
}

export async function getIdentityIssuerStatus() {
  const response = await providerHttp.get('/tds/identity/status')
  return response.data
}

export async function upsertIdentityProfile(payload) {
  const response = await providerHttp.post('/tds/identity/profiles', payload)
  return response.data
}

export async function listIdentityProfiles(params = {}) {
  const response = await providerHttp.get('/tds/identity/profiles', { params })
  return response.data
}

export async function getIdentityProfile(identityId) {
  const response = await providerHttp.get(`/tds/identity/profiles/${encodeURIComponent(identityId)}`)
  return response.data
}

export async function getIdentityProfileByDid(did) {
  const response = await providerHttp.get(`/tds/identity/profiles/by-did/${encodeURIComponent(did)}`)
  return response.data
}

export async function getIdentityProfileByParticipant(participantId) {
  const response = await providerHttp.get(`/tds/identity/profiles/by-participant/${encodeURIComponent(participantId)}`)
  return response.data
}

export async function issueIdentityCredential(payload) {
  const response = await providerHttp.post('/tds/identity/credentials/issue', payload)
  return response.data
}

export async function listIdentityCredentials(params = {}) {
  const response = await providerHttp.get('/tds/identity/credentials', { params })
  return response.data
}

export async function getIdentityCredential(credentialId) {
  const response = await providerHttp.get(`/tds/identity/credentials/${encodeURIComponent(credentialId)}`)
  return response.data
}

export async function getLatestIdentityCredential(params = {}) {
  const response = await providerHttp.get('/tds/identity/credentials/latest-active', { params })
  return response.data
}

export async function revokeIdentityCredential(credentialId, payload = {}) {
  const response = await providerHttp.post(`/tds/identity/credentials/${encodeURIComponent(credentialId)}/revoke`, payload)
  return response.data
}

export async function getContractDefinitionTemplate(params = {}) {
  const response = await providerHttp.get('/tds/templates/contract-definition', { params })
  return response.data
}

export async function listWarehouseTemplates(params = {}) {
  const response = await providerHttp.get('/tds/warehouse-templates', { params })
  return response.data
}

export async function getWarehouseTemplate(templateId) {
  const response = await providerHttp.get(`/tds/warehouse-templates/${encodeURIComponent(templateId)}`)
  return response.data
}

export async function upsertWarehouseTemplate(payload) {
  const response = await providerHttp.post('/tds/warehouse-templates', payload)
  return response.data
}

export async function deleteWarehouseTemplate(templateId) {
  const response = await providerHttp.delete(`/tds/warehouse-templates/${encodeURIComponent(templateId)}`)
  return response.data
}

export async function bootstrapWarehouseTemplates() {
  const response = await providerHttp.post('/tds/warehouse-templates/bootstrap')
  return response.data
}

export async function upsertTdsWallet(payload) {
  const response = await providerHttp.post('/tds/wallets', payload)
  return response.data
}

export async function listTdsWallets(params = {}) {
  const response = await providerHttp.get('/tds/wallets', { params })
  return response.data
}

export async function getTdsWallet(walletUserId, connectorId = '', connectorDid = '') {
  const response = await providerHttp.get(`/tds/wallets/${encodeURIComponent(walletUserId)}`, {
    params: {
      ...(connectorId ? { connectorId } : {}),
      ...(connectorDid ? { connectorDid } : {}),
    },
  })
  return response.data
}

export async function listTdsWalletSettlements(params = {}) {
  const response = await providerHttp.get('/tds/wallet-settlements', { params })
  return response.data
}

export async function getTdsWalletSettlement(settlementId) {
  const response = await providerHttp.get(`/tds/wallet-settlements/${encodeURIComponent(settlementId)}`)
  return response.data
}

export async function createTdsWalletRecharge(payload) {
  const response = await providerHttp.post('/tds/wallet-recharges', payload)
  return response.data
}

export async function listTdsWalletRecharges(params = {}) {
  const response = await providerHttp.get('/tds/wallet-recharges', { params })
  return response.data
}

export async function getTdsWalletRecharge(rechargeId) {
  const response = await providerHttp.get(`/tds/wallet-recharges/${encodeURIComponent(rechargeId)}`)
  return response.data
}

export { extractError, normalizeCollection }
