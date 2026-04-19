<script setup>
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import { routes } from '../router/routes'
import { getFunctionalChecks } from '../api/system'
import { useSessionStore } from '../stores/session'

const route = useRoute()
const sessionStore = useSessionStore()
const navItems = routes.filter((item) => item.path !== '/')
const pageTitle = computed(() => route.meta?.title || '企业协同门户')
const collapsed = ref(false)
const healthState = ref('pending')
const functionalChecks = ref([])

async function refreshChecks() {
  healthState.value = 'pending'
  try {
    const data = await getFunctionalChecks()
    functionalChecks.value = data.checks || []
    healthState.value = 'online'
  } catch {
    functionalChecks.value = []
    healthState.value = 'offline'
  }
}

onMounted(refreshChecks)
</script>

<template>
  <el-container class="portal-shell">
    <el-aside :width="collapsed ? '86px' : '298px'" class="portal-sidebar">
      <div class="brand-box" @click="collapsed = !collapsed">
        <div class="brand-mark">ESA</div>
        <div v-if="!collapsed" class="brand-copy">
          <strong>Enterprise Space</strong>
          <span>统一身份中心与内外部协同门户</span>
        </div>
      </div>

      <div v-if="!collapsed" class="sidebar-card">
        <div class="sidebar-label">产品定位</div>
        <p>内部员工、外部伙伴、租户管理员与资产发布者共用一个统一入口，审批通过后再调用 TDS 底座完成可信交换。</p>
        <div class="split-grid" style="margin-top: 14px;">
          <div class="split-row">
            <span class="split-label">当前租户</span>
            <strong>{{ sessionStore.tenantName }}</strong>
          </div>
          <div class="split-row">
            <span class="split-label">当前身份</span>
            <strong>{{ sessionStore.identityType }}</strong>
          </div>
        </div>
        <div class="sidebar-pills">
          <span class="identity-pill">SSO</span>
          <span class="identity-pill">OIDC</span>
          <span class="identity-pill">OAuth2</span>
          <span class="identity-pill">LDAP</span>
          <span class="identity-pill">多租户</span>
        </div>
      </div>

      <el-menu :default-active="route.path" router :collapse="collapsed" class="nav-menu">
        <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.meta.icon" /></el-icon>
          <template #title>{{ item.meta.title }}</template>
        </el-menu-item>
      </el-menu>

      <div v-if="!collapsed" class="sidebar-card">
        <div class="sidebar-label">功能检查</div>
        <div class="bullet-list">
          <div v-for="item in functionalChecks.slice(0, 3)" :key="item" class="bullet-item">
            <div class="item-detail">{{ item }}</div>
          </div>
        </div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="portal-header">
        <div>
          <div class="header-kicker">Enterprise Identity & Collaboration</div>
          <h1>{{ pageTitle }}</h1>
        </div>
        <div class="header-actions">
          <div class="status-pill pending">{{ sessionStore.tenantCode }}</div>
          <div class="status-pill" :class="healthState">
            {{ healthState === 'online' ? 'API 可用' : healthState === 'offline' ? 'API 未连接' : '正在检查' }}
          </div>
          <el-button plain @click="refreshChecks">
            <el-icon><Refresh /></el-icon>
            再次检查
          </el-button>
        </div>
      </el-header>

      <el-main class="portal-main">
        <router-view v-slot="{ Component }">
          <transition name="screen-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>
