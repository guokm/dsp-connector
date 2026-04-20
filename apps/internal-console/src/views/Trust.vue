<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  extractError,
  getTdsBusinessTransfer,
  getTdsContract,
  getTdsDid,
  getTdsPersistence,
  getTdsStatus,
  getTdsToken,
  getTdsTransfer,
  listTdsBusinessSettlements,
} from '../api/edc'

const loading = ref(false)
const status = ref(null)
const persistence = ref(null)
const didQuery = ref('did:tds:local-node')
const contractQuery = ref('')
const transferQuery = ref('')
const tokenQuery = ref('')
const settlementPublisherQuery = ref('')

const didResult = ref(null)
const contractResult = ref(null)
const transferResult = ref(null)
const tokenResult = ref(null)
const businessResult = ref(null)
const settlementsResult = ref(null)
const currentOrigin = typeof window !== 'undefined' ? window.location.origin : 'https://provider.example.com'
const managementBaseUrl = computed(() => `${currentOrigin}/api/management`)

async function loadStatus() {
  loading.value = true
  try {
    const [statusResult, persistenceResult] = await Promise.all([
      getTdsStatus(),
      getTdsPersistence(),
    ])
    status.value = statusResult
    persistence.value = persistenceResult
  } catch (error) {
    ElMessage.error(`读取状态失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

async function queryDid() {
  if (!didQuery.value) return
  try {
    didResult.value = await getTdsDid(didQuery.value)
  } catch (error) {
    didResult.value = { error: extractError(error) }
  }
}

async function queryContract() {
  if (!contractQuery.value) return
  try {
    contractResult.value = await getTdsContract(contractQuery.value)
  } catch (error) {
    contractResult.value = { error: extractError(error) }
  }
}

async function queryTransfer() {
  if (!transferQuery.value) return
  try {
    transferResult.value = await getTdsTransfer(transferQuery.value)
  } catch (error) {
    transferResult.value = { error: extractError(error) }
  }

  try {
    businessResult.value = await getTdsBusinessTransfer(transferQuery.value)
  } catch (error) {
    businessResult.value = { error: extractError(error) }
  }
}

async function queryToken() {
  if (!tokenQuery.value) return
  try {
    tokenResult.value = await getTdsToken(tokenQuery.value)
  } catch (error) {
    tokenResult.value = { error: extractError(error) }
  }
}

async function querySettlements() {
  try {
    settlementsResult.value = await listTdsBusinessSettlements({
      publisherUserId: settlementPublisherQuery.value,
      limit: 20,
    })
  } catch (error) {
    settlementsResult.value = { error: extractError(error) }
  }
}

function readyText(flag) {
  return flag ? '已就绪' : '待补齐'
}

onMounted(loadStatus)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Trust Explorer</span>
      <h2 class="page-title">治理查询入口，把链上状态和本地事实放在同一张桌面上核对</h2>
      <p class="page-description">
        业务方一般不关心底层 ABI，但一定关心“这次交换到底有没有成功、证据在哪、奖励有没有发”。这页把最关键的治理查询接口直接做成操作台，同时保留命令行查询方法。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="loadStatus">刷新治理状态</el-button>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">治理状态总览</h3>
              <p class="panel-subtitle">前端查询的是 `/api/management/tds/status`，可直接判断链、DID、合同存证和 Token 是否真正可用。</p>
            </div>
          </div>
          <div class="chip-list" v-if="status">
            <span class="chip">区块链: {{ readyText(status.blockchain?.ready) }}</span>
            <span class="chip">DID: {{ readyText(status.did?.ready) }}</span>
            <span class="chip">合同存证: {{ readyText(status.contractAnchoring?.ready) }}</span>
            <span class="chip">Token: {{ readyText(status.token?.ready) }}</span>
            <span class="chip">数字钱包: {{ readyText(status.wallet?.ready) }}</span>
          </div>
          <pre class="data-pre">{{ JSON.stringify(status, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">DID 查询</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/dids/{did}`，用于核验节点身份、服务地址和状态。</p>
            </div>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="didQuery" placeholder="did:tds:provider-node" />
            <el-button type="primary" @click="queryDid">查询</el-button>
          </div>
          <pre class="data-pre">{{ JSON.stringify(didResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">合同存证查询</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/contracts/{contractId}`，可同时看链上状态和本地审计关联。</p>
            </div>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="contractQuery" placeholder="agreement-id" />
            <el-button type="primary" @click="queryContract">查询</el-button>
          </div>
          <pre class="data-pre">{{ JSON.stringify(contractResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">传输审计查询</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/transfers/{transferId}`，重点看数据哈希、字节数、状态、奖励节点和业务归属。</p>
            </div>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="transferQuery" placeholder="transfer-id" />
            <el-button type="primary" @click="queryTransfer">查询</el-button>
          </div>
          <pre class="data-pre">{{ JSON.stringify(transferResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">Token 查询</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/tokens/{nodeAddress}`，可查余额和该节点最近奖励。</p>
            </div>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="tokenQuery" placeholder="0x..." />
            <el-button type="primary" @click="queryToken">查询</el-button>
          </div>
          <pre class="data-pre">{{ JSON.stringify(tokenResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">业务台账查询</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/business/transfers/{transferId}`，用于核对“谁发布、谁申请、谁审批、奖励记给谁”。</p>
            </div>
          </div>
          <pre class="data-pre">{{ JSON.stringify(businessResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">数据落点说明</h3>
              <p class="panel-subtitle">这个接口专门回答“策略、合同、传输、审计、链上数据分别存在哪”。前端查询的是 `/api/management/tds/persistence`。</p>
            </div>
          </div>
          <pre class="data-pre">{{ JSON.stringify(persistence, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">近期业务分账台账</h3>
              <p class="panel-subtitle">对应 `/api/management/tds/business/settlements`，给运营或财务按发布账号快速拉最近的交付与奖励结果。</p>
            </div>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="settlementPublisherQuery" placeholder="按发布账号过滤，例如 user-provider-001" />
            <el-button type="primary" @click="querySettlements">查询</el-button>
          </div>
          <pre class="data-pre">{{ JSON.stringify(settlementsResult, null, 2) }}</pre>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">命令行查询方法</h3>
              <p class="panel-subtitle">业务或运维团队不走前端时，也可以直接用这几类方法排查。</p>
            </div>
          </div>
          <div class="help-list">
            <div class="help-item">
              <div class="help-title">1. 走管理 API</div>
              <div class="help-text">
                `curl -H "x-api-key: password" {{ managementBaseUrl }}/tds/status`，
                `.../persistence`，`.../dids/{did}`，`.../contracts/{contractId}`，`.../transfers/{transferId}`，`.../business/transfers/{transferId}`，`.../tokens/{nodeAddress}`，`.../wallets`，`.../wallet-settlements`。
              </div>
            </div>
            <div class="help-item">
              <div class="help-title">2. 走 FISCO Console</div>
              <div class="help-text">
                可查块高、交易回执和合约状态，例如 `getBlockNumber`、`getTransactionReceipt 0x...`、
                `call DIDRegistry &lt;addr&gt; getDIDDocument did:tds:provider-node`、
                `call DataContractNotary &lt;addr&gt; getTransferLog agreement-id`、
                `call IncentiveToken &lt;addr&gt; balanceOf 0x...`。
              </div>
            </div>
            <div class="help-item">
              <div class="help-title">3. 走 WeBASE</div>
              <div class="help-text">
                适合查看事件日志和交易明细，尤其是 `DIDRegistered`、`TransferCompleted`、`RewardTransferred` 等链上事件。
              </div>
            </div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>
