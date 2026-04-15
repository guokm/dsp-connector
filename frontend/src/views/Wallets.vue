<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createTdsWalletRecharge,
  extractError,
  listTdsWalletRecharges,
  listTdsWalletSettlements,
  listTdsWallets,
  upsertTdsWallet,
} from '../api/edc'

const loading = ref(false)
const saving = ref(false)
const recharging = ref(false)
const wallets = ref([])
const settlements = ref([])
const recharges = ref([])
const dialogVisible = ref(false)
const rechargeDialogVisible = ref(false)
const pageSize = 10
const walletPage = ref(1)
const settlementPage = ref(1)
const rechargePage = ref(1)
const walletTotal = ref(0)
const settlementTotal = ref(0)
const rechargeTotal = ref(0)

const filters = ref({
  walletUserId: '',
  walletDid: '',
  connectorDid: '',
  connectorId: '',
  rechargeStatus: '',
})

const form = ref(defaultForm())
const rechargeForm = ref(defaultRechargeForm())

function defaultForm() {
  return {
    walletUserId: '',
    walletName: '',
    publisherUserId: '',
    publisherOrgId: '',
    ownerDeptId: '',
    connectorDid: '',
    connectorId: '',
    connectorName: '',
    walletAddress: '',
    walletDid: '',
    settlementRatioBps: 10000,
    status: 'ACTIVE',
  }
}

function defaultRechargeForm() {
  return {
    rechargeId: '',
    walletUserId: '',
    walletName: '',
    walletDid: '',
    walletAddress: '',
    connectorDid: '',
    connectorId: '',
    amount: 1,
    operatorId: 'console-admin',
    operatorName: '控制台管理员',
    reason: '运营手工充值',
    sourceType: 'MANUAL_TOPUP',
  }
}

const totalBalance = computed(() => wallets.value.reduce((sum, item) => sum + Number(item.balance || 0), 0))
const totalSettlement = computed(() => settlements.value.reduce((sum, item) => sum + Number(item.settlementAmount || 0), 0))
const totalRecharge = computed(() => recharges.value.reduce((sum, item) => sum + Number(item.amount || 0), 0))
const walletRows = computed(() =>
  wallets.value.flatMap((wallet) => {
    const bindings = Array.isArray(wallet.connectorBindings) && wallet.connectorBindings.length
      ? wallet.connectorBindings
      : [null]

    return bindings.map((binding) => ({
      ...wallet,
      connectorDid: binding?.connectorDid || '',
      connectorId: binding?.connectorId || '',
      connectorName: binding?.connectorName || '',
      settlementRatioBps: Number(binding?.settlementRatioBps ?? 10000),
      bindingStatus: binding?.status || wallet.status || 'ACTIVE',
    }))
  }),
)
const totalBindings = computed(() => walletRows.value.length)

async function load() {
  loading.value = true
  const walletParams = {
    walletUserId: filters.value.walletUserId,
    connectorDid: filters.value.connectorDid,
    connectorId: filters.value.connectorId,
    offset: (walletPage.value - 1) * pageSize,
    limit: pageSize,
  }
  const settlementParams = {
    walletUserId: filters.value.walletUserId,
    connectorDid: filters.value.connectorDid,
    connectorId: filters.value.connectorId,
    offset: (settlementPage.value - 1) * pageSize,
    limit: pageSize,
  }
  const rechargeParams = {
    walletUserId: filters.value.walletUserId,
    walletDid: filters.value.walletDid,
    connectorDid: filters.value.connectorDid,
    connectorId: filters.value.connectorId,
    status: filters.value.rechargeStatus,
    offset: (rechargePage.value - 1) * pageSize,
    limit: pageSize,
  }

  const [walletResult, settlementResult, rechargeResult] = await Promise.allSettled([
    listTdsWallets(walletParams),
    listTdsWalletSettlements(settlementParams),
    listTdsWalletRecharges(rechargeParams),
  ])

  wallets.value = walletResult.status === 'fulfilled' ? walletResult.value.items || [] : []
  settlements.value = settlementResult.status === 'fulfilled' ? settlementResult.value.items || [] : []
  recharges.value = rechargeResult.status === 'fulfilled' ? rechargeResult.value.items || [] : []
  walletTotal.value = walletResult.status === 'fulfilled' ? Number(walletResult.value.total || 0) : 0
  settlementTotal.value = settlementResult.status === 'fulfilled' ? Number(settlementResult.value.total || 0) : 0
  rechargeTotal.value = rechargeResult.status === 'fulfilled' ? Number(rechargeResult.value.total || 0) : 0

  if (walletResult.status === 'rejected') {
    ElMessage.error(`读取钱包失败: ${extractError(walletResult.reason)}`)
  }
  if (settlementResult.status === 'rejected') {
    ElMessage.error(`读取分账流水失败: ${extractError(settlementResult.reason)}`)
  }
  if (rechargeResult.status === 'rejected') {
    ElMessage.error(`读取充值流水失败: ${extractError(rechargeResult.reason)}`)
  }
  loading.value = false
}

async function saveWallet() {
  if (!form.value.walletUserId || (!form.value.connectorDid && !form.value.connectorId)) {
    ElMessage.warning('钱包账号以及 Connector DID 或 Connector 标识必填。')
    return
  }

  saving.value = true
  try {
    await upsertTdsWallet(form.value)
    ElMessage.success('钱包账户已保存。')
    dialogVisible.value = false
    form.value = defaultForm()
    await load()
  } catch (error) {
    ElMessage.error(`保存钱包失败: ${extractError(error)}`)
  } finally {
    saving.value = false
  }
}

async function submitRecharge() {
  if (!rechargeForm.value.walletUserId && !rechargeForm.value.walletDid) {
    ElMessage.warning('至少需要钱包账号或钱包 DID。')
    return
  }
  if (!Number(rechargeForm.value.amount) || Number(rechargeForm.value.amount) <= 0) {
    ElMessage.warning('充值数量必须大于 0。')
    return
  }

  recharging.value = true
  try {
    const result = await createTdsWalletRecharge({
      ...rechargeForm.value,
      amount: Number(rechargeForm.value.amount),
    })
    const chainBalanceText = result?.chainBalance != null ? `，链上余额 ${result.chainBalance}` : ''
    ElMessage.success(`充值请求已提交，状态 ${result.status || '-'}${chainBalanceText}`)
    rechargeDialogVisible.value = false
    rechargeForm.value = defaultRechargeForm()
    await load()
  } catch (error) {
    ElMessage.error(`充值失败: ${extractError(error)}`)
  } finally {
    recharging.value = false
  }
}

function editWallet(row) {
  form.value = {
    walletUserId: row.walletUserId || '',
    walletName: row.walletName || '',
    publisherUserId: row.publisherUserId || '',
    publisherOrgId: row.publisherOrgId || '',
    ownerDeptId: row.ownerDeptId || '',
    connectorDid: row.connectorDid || '',
    connectorId: row.connectorId || '',
    connectorName: row.connectorName || '',
    walletAddress: row.walletAddress || '',
    walletDid: row.walletDid || '',
    settlementRatioBps: Number(row.settlementRatioBps || 10000),
    status: row.bindingStatus || row.status || 'ACTIVE',
  }
  dialogVisible.value = true
}

function openRecharge(row = null) {
  rechargeForm.value = {
    ...defaultRechargeForm(),
    walletUserId: row?.walletUserId || '',
    walletName: row?.walletName || '',
    walletDid: row?.walletDid || '',
    walletAddress: row?.walletAddress || '',
    connectorDid: row?.connectorDid || '',
    connectorId: row?.connectorId || '',
    reason: row?.walletName ? `${row.walletName} 手工充值` : '运营手工充值',
  }
  rechargeDialogVisible.value = true
}

function formatRatio(value) {
  return `${(Number(value || 0) / 100).toFixed(2)}%`
}

function tagType(status) {
  if (status === 'CONFIRMED' || status === 'ANCHORED' || status === 'LOCAL_RECORDED') return 'success'
  if (status === 'FAILED' || status === 'ANCHOR_FAILED') return 'danger'
  if (`${status || ''}`.startsWith('SKIPPED')) return 'warning'
  return 'info'
}

function handleWalletPageChange(page) {
  walletPage.value = page
  load()
}

function handleSettlementPageChange(page) {
  settlementPage.value = page
  load()
}

function handleRechargePageChange(page) {
  rechargePage.value = page
  load()
}

function searchWallets() {
  walletPage.value = 1
  settlementPage.value = 1
  rechargePage.value = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Digital Wallet</span>
      <h2 class="page-title">把钱包主档、Connector 绑定、手工充值和分账流水收口到同一张运营工作台</h2>
      <p class="page-description">
        这里既维护“钱包主档 + Connector DID 绑定关系”，也支持按钱包 DID 做手工链上充值。运营补贴、预充值、演示联调都走同一套可审计流水。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="dialogVisible = true">新增钱包</el-button>
        <el-button type="success" plain @click="openRecharge()">手工充值</el-button>
        <el-button plain @click="load">刷新数据</el-button>
      </div>
    </section>

    <section class="panel-grid" v-loading="loading">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">钱包账户</h3>
              <p class="panel-subtitle">先看钱包主档和 Connector 绑定，再核对这个钱包已经累计分账了多少、是否具备充值条件。</p>
            </div>
          </div>
          <div class="chip-list">
            <span class="chip">钱包主档数: {{ wallets.length }}</span>
            <span class="chip">绑定数: {{ totalBindings }}</span>
            <span class="chip">累计余额: {{ totalBalance }}</span>
            <span class="chip">累计分账量: {{ totalSettlement }}</span>
            <span class="chip">累计充值量: {{ totalRecharge }}</span>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="filters.walletUserId" placeholder="按钱包账号过滤，例如 user-provider-001" />
            <el-input v-model="filters.walletDid" placeholder="按钱包 DID 过滤，例如 did:tds:user-wallet-001" />
            <el-input v-model="filters.connectorDid" placeholder="按 Connector DID 过滤，例如 did:tds:warehouse-node" />
            <el-input v-model="filters.connectorId" placeholder="按 Connector 过滤，例如 connector-shanghai-provider" />
            <el-select v-model="filters.rechargeStatus" placeholder="充值状态" clearable>
              <el-option label="CONFIRMED" value="CONFIRMED" />
              <el-option label="LOCAL_RECORDED" value="LOCAL_RECORDED" />
              <el-option label="FAILED" value="FAILED" />
              <el-option label="PENDING" value="PENDING" />
            </el-select>
            <el-button type="primary" @click="searchWallets">查询</el-button>
          </div>
          <el-table :data="walletRows" stripe>
            <el-table-column prop="walletUserId" label="钱包账号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="walletName" label="钱包名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="walletDid" label="钱包 DID" min-width="180" show-overflow-tooltip />
            <el-table-column label="发布 Connector" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">{{ row.connectorName || row.connectorId || '-' }}</template>
            </el-table-column>
            <el-table-column prop="connectorDid" label="Connector DID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="walletAddress" label="链上地址" min-width="180" show-overflow-tooltip />
            <el-table-column prop="settlementRatioBps" label="分账比例" width="120">
              <template #default="{ row }">{{ formatRatio(row.settlementRatioBps) }}</template>
            </el-table-column>
            <el-table-column prop="balance" label="累计余额" width="120" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">{{ row.bindingStatus || row.status || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="140">
              <template #default="{ row }">
                <el-button type="primary" link @click="editWallet(row)">编辑</el-button>
                <el-button type="success" link @click="openRecharge(row)">充值</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!walletRows.length" description="还没有钱包绑定。先把钱包 DID 和 Connector DID 的关系配起来。" />
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="walletPage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="walletTotal"
              @current-change="handleWalletPageChange"
            />
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">分账流水</h3>
              <p class="panel-subtitle">这里看平台奖励后给用户钱包的二次分账结果，重点核对来源奖励、分账数量、状态和链上交易哈希。</p>
            </div>
          </div>
          <el-table :data="settlements" stripe>
            <el-table-column prop="settlementId" label="分账 ID" min-width="240" show-overflow-tooltip />
            <el-table-column prop="publisherUserId" label="发布账号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="walletUserId" label="钱包账号" min-width="130" show-overflow-tooltip />
            <el-table-column label="Connector" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.connectorName || row.connectorId || '-' }}</template>
            </el-table-column>
            <el-table-column prop="sourceRewardAmount" label="来源奖励" width="110" />
            <el-table-column prop="settlementAmount" label="分账数量" width="110" />
            <el-table-column prop="status" label="状态" width="130">
              <template #default="{ row }">
                <el-tag :type="tagType(row.status)" effect="light">{{ row.status || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="txHash" label="链上交易" min-width="220" show-overflow-tooltip />
          </el-table>
          <el-empty v-if="!settlements.length" description="还没有分账流水。等真实传输完成并触发奖励后，这里会自动出现。" />
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="settlementPage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="settlementTotal"
              @current-change="handleSettlementPageChange"
            />
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">充值流水</h3>
              <p class="panel-subtitle">给钱包 DID 手工充值后，这里会记录充值单号、数量、状态和链上交易哈希，便于补偿和核账。</p>
            </div>
          </div>
          <el-table :data="recharges" stripe>
            <el-table-column prop="rechargeId" label="充值单号" min-width="240" show-overflow-tooltip />
            <el-table-column prop="walletUserId" label="钱包账号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="walletDid" label="钱包 DID" min-width="180" show-overflow-tooltip />
            <el-table-column label="Connector" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">{{ row.connectorId || row.connectorDid || '-' }}</template>
            </el-table-column>
            <el-table-column prop="amount" label="充值数量" width="110" />
            <el-table-column prop="operatorName" label="操作人" min-width="120" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="130">
              <template #default="{ row }">
                <el-tag :type="tagType(row.status)" effect="light">{{ row.status || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="txHash" label="链上交易" min-width="220" show-overflow-tooltip />
          </el-table>
          <el-empty v-if="!recharges.length" description="还没有充值流水。可直接在上面的钱包行点击“充值”发起。"/>
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="rechargePage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="rechargeTotal"
              @current-change="handleRechargePageChange"
            />
          </div>
        </div>
      </article>
    </section>

    <el-dialog v-model="dialogVisible" title="配置数字钱包" width="760px">
      <el-form :model="form" label-width="130px">
        <el-form-item label="钱包账号">
          <el-input v-model="form.walletUserId" placeholder="user-provider-001" />
        </el-form-item>
        <el-form-item label="钱包名称">
          <el-input v-model="form.walletName" placeholder="风险中心钱包" />
        </el-form-item>
        <el-form-item label="发布账号">
          <el-input v-model="form.publisherUserId" placeholder="默认与钱包账号一致，可选补充" />
        </el-form-item>
        <el-form-item label="发布机构">
          <el-input v-model="form.publisherOrgId" placeholder="org-provider" />
        </el-form-item>
        <el-form-item label="归属部门">
          <el-input v-model="form.ownerDeptId" placeholder="dept-risk-center" />
        </el-form-item>
        <el-form-item label="Connector DID">
          <el-input v-model="form.connectorDid" placeholder="did:tds:warehouse-node" />
        </el-form-item>
        <el-form-item label="Connector 标识">
          <el-input v-model="form.connectorId" placeholder="connector-shanghai-provider" />
        </el-form-item>
        <el-form-item label="Connector 名称">
          <el-input v-model="form.connectorName" placeholder="上海生产 Connector" />
        </el-form-item>
        <el-form-item label="钱包地址">
          <el-input v-model="form.walletAddress" placeholder="0x..." />
        </el-form-item>
        <el-form-item label="钱包 DID">
          <el-input v-model="form.walletDid" placeholder="did:tds:user-wallet-001" />
        </el-form-item>
        <el-form-item label="分账比例(BPS)">
          <el-input-number v-model="form.settlementRatioBps" :min="0" :max="10000" :step="100" />
          <div class="form-tip">`10000 = 100%`，`7000 = 70%`。这个比例是“钱包 DID 与当前 Connector DID 关系”上的分账比例。</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="ACTIVE" value="ACTIVE" />
            <el-option label="DISABLED" value="DISABLED" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveWallet">保存钱包</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rechargeDialogVisible" title="给钱包 DID 充值" width="720px">
      <el-form :model="rechargeForm" label-width="130px">
        <el-form-item label="充值单号">
          <el-input v-model="rechargeForm.rechargeId" placeholder="可选；为空时系统自动生成幂等单号" />
        </el-form-item>
        <el-form-item label="钱包账号">
          <el-input v-model="rechargeForm.walletUserId" placeholder="user-provider-001" />
        </el-form-item>
        <el-form-item label="钱包名称">
          <el-input v-model="rechargeForm.walletName" disabled />
        </el-form-item>
        <el-form-item label="钱包 DID">
          <el-input v-model="rechargeForm.walletDid" placeholder="did:tds:user-wallet-001" />
        </el-form-item>
        <el-form-item label="钱包地址">
          <el-input v-model="rechargeForm.walletAddress" placeholder="可选，用于校验当前 DID 绑定的钱包地址" />
        </el-form-item>
        <el-form-item label="Connector DID">
          <el-input v-model="rechargeForm.connectorDid" placeholder="可选，用于限定某个 Connector 绑定关系" />
        </el-form-item>
        <el-form-item label="Connector 标识">
          <el-input v-model="rechargeForm.connectorId" placeholder="可选，例如 connector-shanghai-provider" />
        </el-form-item>
        <el-form-item label="充值数量">
          <el-input-number v-model="rechargeForm.amount" :min="1" :step="1" />
          <div class="form-tip">数量单位是整数 TDST。当前实现会把充值事实写入链上，并落本地充值流水。</div>
        </el-form-item>
        <el-form-item label="操作人 ID">
          <el-input v-model="rechargeForm.operatorId" placeholder="console-admin" />
        </el-form-item>
        <el-form-item label="操作人名称">
          <el-input v-model="rechargeForm.operatorName" placeholder="控制台管理员" />
        </el-form-item>
        <el-form-item label="充值原因">
          <el-input v-model="rechargeForm.reason" placeholder="例如：演示预充值 / 运营补贴 / 联调测试" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="rechargeDialogVisible = false">取消</el-button>
        <el-button type="success" :loading="recharging" @click="submitRecharge">提交充值</el-button>
      </template>
    </el-dialog>
  </div>
</template>
