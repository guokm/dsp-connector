<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  bootstrapWarehouseTemplates,
  deleteWarehouseTemplate,
  extractError,
  listWarehouseTemplates,
  upsertWarehouseTemplate,
} from '../api/edc'

const loading = ref(false)
const saving = ref(false)
const bootstrapping = ref(false)
const templates = ref([])
const dialogVisible = ref(false)
const editable = ref(false)
const sourceOfTruth = ref('FILE_FALLBACK')
const originalTemplateId = ref('')

const filters = ref({
  keyword: '',
  includeDisabled: false,
})

const form = ref(defaultForm())

function defaultForm() {
  return {
    templateId: '',
    name: '',
    description: '',
    mode: 'HTTP',
    endpoint: '',
    sqlText: '',
    tableName: '',
    httpMethod: 'GET',
    bodyTemplate: '',
    headersJson: '',
    fileName: '',
    mediaType: 'text/csv',
    timeoutSeconds: 30,
    fetchSize: 500,
    nodeDid: 'did:tds:warehouse-node',
    transferType: 'OUT',
    parameterExample: '',
    parameterDescription: '',
    enabled: true,
  }
}

const activeCount = computed(() => templates.value.filter((item) => item.enabled).length)
const httpCount = computed(() => templates.value.filter((item) => item.mode === 'HTTP').length)
const jdbcCount = computed(() => templates.value.filter((item) => item.mode === 'JDBC').length)
const canEdit = computed(() => editable.value)

async function load() {
  loading.value = true
  try {
    const result = await listWarehouseTemplates({
      keyword: filters.value.keyword,
      includeDisabled: filters.value.includeDisabled,
      limit: 200,
    })
    templates.value = result.items || []
    editable.value = Boolean(result.editable)
    sourceOfTruth.value = result.sourceOfTruth || 'FILE_FALLBACK'
  } catch (error) {
    ElMessage.error(`读取查询模板失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  originalTemplateId.value = ''
  form.value = defaultForm()
  dialogVisible.value = true
}

function editTemplate(row) {
  originalTemplateId.value = row.templateId || ''
  form.value = {
    ...defaultForm(),
    ...row,
    headersJson: row.headersJson || '',
    enabled: row.enabled !== false,
  }
  dialogVisible.value = true
}

async function saveTemplate() {
  if (!form.value.templateId || !form.value.endpoint) {
    ElMessage.warning('模板 ID 和执行入口必填。')
    return
  }

  if (form.value.mode === 'JDBC' && !form.value.sqlText && !form.value.tableName) {
    ElMessage.warning('JDBC 模板至少需要填写 SQL 模板或表名。')
    return
  }

  saving.value = true
  try {
    await upsertWarehouseTemplate(form.value)
    ElMessage.success(originalTemplateId.value ? '查询模板已更新。' : '查询模板已创建。')
    dialogVisible.value = false
    form.value = defaultForm()
    originalTemplateId.value = ''
    await load()
  } catch (error) {
    ElMessage.error(`保存查询模板失败: ${extractError(error)}`)
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除查询模板 ${row.templateId} 吗？`, '删除查询模板', { type: 'warning' })
    await deleteWarehouseTemplate(row.templateId)
    ElMessage.success('查询模板已删除。')
    await load()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(`删除查询模板失败: ${extractError(error)}`)
    }
  }
}

async function handleBootstrap() {
  bootstrapping.value = true
  try {
    const result = await bootstrapWarehouseTemplates()
    ElMessage.success(`已导入默认模板，新增 ${result.seeded || 0} 条，跳过 ${result.skipped || 0} 条。`)
    await load()
  } catch (error) {
    ElMessage.error(`导入默认模板失败: ${extractError(error)}`)
  } finally {
    bootstrapping.value = false
  }
}

function sourceTagType(source) {
  return source === 'DATABASE' ? 'success' : 'info'
}

function statusTagType(enabled) {
  return enabled ? 'success' : 'warning'
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Warehouse Templates</span>
      <h2 class="page-title">把 `queryTemplateId -> JDBC/HTTP 执行映射` 从文件提升成可运营维护的台账</h2>
      <p class="page-description">
        这页维护的是数仓查询模板本身，不是资产。运行时会优先从 MySQL 表读取模板；`warehouse-queries.properties` 继续保留做启动种子和兜底，这样联调和生产运维都能兼顾。
      </p>
      <div class="page-actions">
        <el-button type="primary" :disabled="!canEdit" @click="openCreate">新增模板</el-button>
        <el-button plain :disabled="!canEdit" :loading="bootstrapping" @click="handleBootstrap">导入默认模板</el-button>
        <el-button plain @click="load">刷新模板</el-button>
      </div>
    </section>

    <section class="panel-grid" v-loading="loading">
      <article class="panel-card" data-span="8">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">模板清单</h3>
              <p class="panel-subtitle">先看模板来源、是否启用、实际执行入口和参数示例，再决定要不要调整资产里的 `queryTemplateId`。</p>
            </div>
          </div>
          <div class="chip-list">
            <span class="chip">总数: {{ templates.length }}</span>
            <span class="chip">启用中: {{ activeCount }}</span>
            <span class="chip">HTTP: {{ httpCount }}</span>
            <span class="chip">JDBC: {{ jdbcCount }}</span>
            <span class="chip">来源: {{ sourceOfTruth }}</span>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="filters.keyword" placeholder="按模板 ID、名称、执行入口过滤" />
            <el-switch v-model="filters.includeDisabled" inline-prompt active-text="含停用" inactive-text="仅启用" />
            <el-button type="primary" @click="load">查询</el-button>
          </div>
          <el-table :data="templates" stripe>
            <el-table-column prop="templateId" label="模板 ID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="name" label="模板名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="模式" width="100">
              <template #default="{ row }">
                <el-tag :type="row.mode === 'HTTP' ? 'success' : 'warning'">{{ row.mode }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="执行入口" min-width="280" show-overflow-tooltip>
              <template #default="{ row }">
                {{ row.endpoint || row.tableName || '-' }}
              </template>
            </el-table-column>
            <el-table-column prop="parameterExample" label="参数示例" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.enabled)">{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="130">
              <template #default="{ row }">
                <el-tag :type="sourceTagType(row.source)">{{ row.source }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="updateTime" label="更新时间" min-width="170" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link :disabled="!row.editable" @click="editTemplate(row)">编辑</el-button>
                <el-button type="danger" link :disabled="!row.editable" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!templates.length" description="还没有查询模板。可以先导入默认模板，再按业务口径微调。" />
        </div>
      </article>

      <article class="panel-card" data-span="4">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">维护原则</h3>
              <p class="panel-subtitle">这一页的目标不是让运营写 SQL，而是把模板编号、参数约定和真实执行入口管理成稳定口径。</p>
            </div>
          </div>
          <div class="help-list">
            <div class="help-item">
              <div class="help-title">为什么改成表</div>
              <div class="help-text">模板是运营配置，不是代码。放表里以后可以在线新增、停用、修正目标地址，不需要重新打包 Connector。</div>
            </div>
            <div class="help-item">
              <div class="help-title">运行时优先级</div>
              <div class="help-text">运行时优先读 MySQL 表；如果数据库不可写或模板不存在，才回退到 `warehouse-queries.properties`。</div>
            </div>
            <div class="help-item">
              <div class="help-title">参数约定</div>
              <div class="help-text">资产里仍然只填 `queryTemplateId` 和 `queryParams`。例如 `2026-04-07|ALL` 会依次替换 `${0}`、`${1}`。</div>
            </div>
            <div class="help-item">
              <div class="help-title">导入默认模板</div>
              <div class="help-text">“导入默认模板”只会把文件里的模板种进表，不会覆盖你已经在线维护过的同名模板。</div>
            </div>
            <div class="help-item">
              <div class="help-title">只读场景</div>
              <div class="help-text">如果当前环境没有启用 MySQL 审计库，这里会退化成只读展示，你仍然可以看到文件兜底模板，但不能在线修改。</div>
            </div>
          </div>
        </div>
      </article>
    </section>

    <el-dialog v-model="dialogVisible" title="维护查询模板" width="920px">
      <el-form :model="form" label-width="140px">
        <el-form-item label="模板 ID">
          <el-input v-model="form.templateId" placeholder="mockCustomerRisk" :disabled="Boolean(originalTemplateId)" />
          <div class="form-tip">资产里填的就是这个 ID。建议稳定命名，不要把业务日期、机构名这类动态信息放进模板 ID。</div>
        </el-form-item>
        <el-form-item label="模板名称">
          <el-input v-model="form.name" placeholder="客户风险快照" />
        </el-form-item>
        <el-form-item label="模板说明">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="写清楚口径、来源、适用人群和更新频率。" />
        </el-form-item>
        <el-form-item label="执行模式">
          <el-radio-group v-model="form.mode">
            <el-radio-button label="HTTP">HTTP</el-radio-button>
            <el-radio-button label="JDBC">JDBC</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="执行入口">
          <el-input v-model="form.endpoint" :placeholder="form.mode === 'HTTP' ? 'http://mock-warehouse:8090/query/customer_risk?bizDate=${0}&region=${1}' : 'jdbc:mysql://warehouse.example.com:3306/risk_dw'" />
          <div class="form-tip">HTTP 模板填接口地址；JDBC 模板这里填 JDBC URL。</div>
        </el-form-item>
        <el-form-item v-if="form.mode === 'JDBC'" label="SQL 模板">
          <el-input v-model="form.sqlText" type="textarea" :rows="3" placeholder="SELECT ... WHERE biz_date = ?" />
          <div class="form-tip">JDBC 模板至少填写 SQL 模板或表名其一。占位参数仍由 `queryParams` 顺序提供。</div>
        </el-form-item>
        <el-form-item v-if="form.mode === 'JDBC'" label="表名白名单">
          <el-input v-model="form.tableName" placeholder="customer_risk_snapshot" />
        </el-form-item>
        <el-form-item v-if="form.mode === 'HTTP'" label="HTTP 方法">
          <el-input v-model="form.httpMethod" placeholder="GET / POST" />
        </el-form-item>
        <el-form-item v-if="form.mode === 'HTTP'" label="Body 模板">
          <el-input v-model="form.bodyTemplate" type="textarea" :rows="2" placeholder='{"bizDate":"${0}","region":"${1}"}' />
        </el-form-item>
        <el-form-item v-if="form.mode === 'HTTP'" label="请求头 JSON">
          <el-input v-model="form.headersJson" type="textarea" :rows="3" placeholder='{"Authorization":"Bearer xxx","X-Tenant":"risk"}' />
          <div class="form-tip">使用标准 JSON 对象。留空表示没有额外 Header。</div>
        </el-form-item>
        <el-form-item label="输出文件名">
          <el-input v-model="form.fileName" placeholder="customer-risk.csv" />
        </el-form-item>
        <el-form-item label="输出类型">
          <el-input v-model="form.mediaType" placeholder="text/csv" />
        </el-form-item>
        <el-form-item label="参数示例">
          <el-input v-model="form.parameterExample" placeholder="2026-04-07|ALL" />
        </el-form-item>
        <el-form-item label="参数说明">
          <el-input v-model="form.parameterDescription" type="textarea" :rows="2" placeholder="第 1 位为业务日期，第 2 位为区域编码" />
        </el-form-item>
        <el-form-item label="节点 DID">
          <el-input v-model="form.nodeDid" placeholder="did:tds:warehouse-node" />
        </el-form-item>
        <el-form-item label="传输方向">
          <el-input v-model="form.transferType" placeholder="OUT" />
        </el-form-item>
        <el-form-item label="超时 / 抓取批次">
          <div class="toolbar-actions">
            <el-input-number v-model="form.timeoutSeconds" :min="1" :max="600" />
            <el-input-number v-model="form.fetchSize" :min="1" :max="5000" />
          </div>
        </el-form-item>
        <el-form-item label="是否启用">
          <el-switch v-model="form.enabled" inline-prompt active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveTemplate">保存模板</el-button>
      </template>
    </el-dialog>
  </div>
</template>
