<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { routes } from './router'
import { getTdsStatus, healthCheck } from './api/edc'

const route = useRoute()
const connectorStatus = ref('checking')
const statusSummary = ref(null)
const collapsed = ref(false)

const navItems = routes.filter((item) => item.path !== '/')
const pageTitle = computed(() => route.meta?.title || '控制台')

const readiness = computed(() => {
  const status = statusSummary.value
  if (!status) return []

  return [
    {
      key: 'blockchain',
      label: '区块链',
      ready: Boolean(status.blockchain?.ready),
      detail: status.blockchain?.enabled ? (status.blockchain?.peer || '已启用') : '未启用',
    },
    {
      key: 'did',
      label: 'DID',
      ready: Boolean(status.did?.ready),
      detail: status.did?.localDid || '未注册',
    },
    {
      key: 'contractAnchoring',
      label: '合同存证',
      ready: Boolean(status.contractAnchoring?.ready),
      detail: status.contractAnchoring?.service || '未接入',
    },
    {
      key: 'token',
      label: 'Token',
      ready: Boolean(status.token?.ready),
      detail: status.token?.service || '未接入',
    },
    {
      key: 'wallet',
      label: '数字钱包',
      ready: Boolean(status.wallet?.ready),
      detail: status.wallet?.chainReady ? 'MySQL + 链上' : status.wallet?.enabled ? 'MySQL 台账已启用' : '未接入',
    },
  ]
})

async function refreshStatus() {
  connectorStatus.value = 'checking'
  try {
    await healthCheck()
    connectorStatus.value = 'online'
  } catch {
    connectorStatus.value = 'offline'
  }

  try {
    statusSummary.value = await getTdsStatus()
  } catch {
    statusSummary.value = null
  }
}

onMounted(refreshStatus)
</script>

<template>
  <el-container class="app-shell">
    <el-aside :width="collapsed ? '88px' : '284px'" class="app-sidebar">
      <div class="brand-card" @click="collapsed = !collapsed">
        <div class="brand-mark">
          <span class="brand-mark-inner">TDS</span>
        </div>
        <div v-if="!collapsed" class="brand-copy">
          <strong>Trusted Data Space</strong>
          <span>生产级治理与传输控制台</span>
        </div>
      </div>

      <div v-if="!collapsed" class="sidebar-intro">
        <div class="status-pill" :class="connectorStatus === 'online' ? 'online' : connectorStatus === 'offline' ? 'offline' : 'pending'">
          {{ connectorStatus === 'online' ? 'Connector 在线' : connectorStatus === 'offline' ? 'Connector 离线' : '正在探测' }}
        </div>
        <p>
          这套控制台覆盖资产注册、策略与合同定义、传输执行、链上审计和 Token 台账，适合直接给业务与运维团队协同使用。
        </p>
      </div>

      <el-menu
        :default-active="route.path"
        router
        :collapse="collapsed"
        class="nav-menu"
      >
        <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.meta.icon" /></el-icon>
          <template #title>{{ item.meta.title }}</template>
        </el-menu-item>
      </el-menu>

      <div v-if="!collapsed" class="sidebar-readiness">
        <div class="sidebar-section-title">治理模块</div>
        <div class="readiness-list">
          <div v-for="item in readiness" :key="item.key" class="readiness-item">
            <span class="dot" :class="{ ready: item.ready }" />
            <div>
              <strong>{{ item.label }}</strong>
              <small>{{ item.detail }}</small>
            </div>
          </div>
        </div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="app-header">
        <div>
          <div class="header-kicker">可信数据空间运行席位</div>
          <h1>{{ pageTitle }}</h1>
        </div>
        <div class="header-actions">
          <div class="status-pill" :class="connectorStatus === 'online' ? 'online' : connectorStatus === 'offline' ? 'offline' : 'pending'">
            {{ connectorStatus === 'online' ? '健康' : connectorStatus === 'offline' ? '故障' : '检测中' }}
          </div>
          <el-button plain @click="refreshStatus">
            <el-icon><Refresh /></el-icon>
            同步状态
          </el-button>
        </div>
      </el-header>

      <el-main class="app-main">
        <router-view v-slot="{ Component }">
          <transition name="screen-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
  width: 100%;
  overflow-x: clip;
}

.app-shell > .el-container {
  min-width: 0;
}

.app-sidebar {
  box-sizing: border-box;
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 18px;
  border-right: 1px solid rgba(21, 32, 29, 0.08);
  background:
    linear-gradient(180deg, rgba(17, 40, 35, 0.96), rgba(25, 53, 45, 0.92)),
    rgba(17, 40, 35, 0.95);
  color: #f7f3eb;
  overflow-x: hidden;
}

.brand-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border-radius: 26px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.12), rgba(197, 101, 36, 0.14));
  cursor: pointer;
}

.brand-mark {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(200, 161, 77, 0.36), rgba(197, 101, 36, 0.72));
  color: #fff7ef;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.brand-mark-inner {
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.18em;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.brand-copy strong {
  font-size: 14px;
  letter-spacing: 0.05em;
}

.brand-copy span,
.sidebar-intro p {
  color: rgba(247, 243, 235, 0.72);
  font-size: 12px;
  line-height: 1.7;
}

.sidebar-intro,
.sidebar-readiness {
  padding: 16px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.nav-menu {
  flex: 1;
  border: none;
  background: transparent;
}

:deep(.nav-menu .el-menu-item) {
  margin-bottom: 8px;
  border-radius: 16px;
  color: rgba(247, 243, 235, 0.72);
}

:deep(.nav-menu .el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff7ef;
}

:deep(.nav-menu .el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(200, 161, 77, 0.22), rgba(31, 92, 79, 0.32));
  color: #fff7ef;
}

.sidebar-section-title {
  margin-bottom: 12px;
  color: rgba(247, 243, 235, 0.6);
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.readiness-list {
  display: grid;
  gap: 12px;
}

.readiness-item {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  min-width: 0;
}

.readiness-item > div {
  min-width: 0;
}

.readiness-item strong {
  display: block;
  font-size: 13px;
  word-break: break-word;
}

.readiness-item small {
  display: block;
  margin-top: 4px;
  color: rgba(247, 243, 235, 0.6);
  line-height: 1.5;
  overflow-wrap: anywhere;
}

.dot {
  margin-top: 4px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(197, 101, 36, 0.8);
  box-shadow: 0 0 0 5px rgba(197, 101, 36, 0.12);
}

.dot.ready {
  background: #8fd3b8;
  box-shadow: 0 0 0 5px rgba(143, 211, 184, 0.14);
}

.app-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 22px 28px 8px;
  background: transparent;
}

.app-header h1 {
  margin: 10px 0 0;
  font-family: "Iowan Old Style", "Songti SC", Georgia, serif;
  font-size: clamp(26px, 3vw, 34px);
  letter-spacing: -0.03em;
}

.header-kicker {
  color: var(--tds-muted);
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.header-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.app-main {
  padding: 14px 28px 28px;
  min-width: 0;
  overflow-x: hidden;
}

.screen-fade-enter-active,
.screen-fade-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.screen-fade-enter-from,
.screen-fade-leave-to {
  opacity: 0;
  transform: translateY(6px);
}

@media (max-width: 960px) {
  .app-shell {
    flex-direction: column;
  }

  .app-sidebar {
    width: 100%;
    padding-bottom: 10px;
  }

  .app-header,
  .app-main {
    padding-left: 18px;
    padding-right: 18px;
  }
}
</style>
