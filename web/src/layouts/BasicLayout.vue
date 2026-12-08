<template>
  <div class="layout">
    <header class="topbar">
      <RouterLink class="brand display" to="/">
        <span class="dot"></span>EPMS
      </RouterLink>
      <nav class="links">
        <RouterLink v-for="item in navItems" :key="item.path" :to="item.path">
          {{ item.label }}
        </RouterLink>
      </nav>
      <div class="user">
        <span class="user-chip"><User :size="15" /> {{ session.nickname || '管理端' }}</span>
        <el-tooltip content="退出登录" placement="bottom">
          <button class="logout" @click="exit"><LogOut :size="15" /></button>
        </el-tooltip>
      </div>
    </header>
    <main class="body">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { LogOut, User } from 'lucide-vue-next'
import { useSessionStore } from '@/stores/session'

const router = useRouter()
const session = useSessionStore()

/** 登录返回的菜单树优先，未登记菜单时回退到前端静态导航 */
const FALLBACK_NAV = [
  { label: '驾驶舱', path: '/' },
  { label: '导出任务', path: '/exports' },
  { label: '部门统计', path: '/departments' },
  { label: '考核明细', path: '/metric-details' },
  { label: '批量操作', path: '/batch-ops' },
  { label: '通知记录', path: '/notifications' },
  { label: '配置管理', path: '/config' },
  { label: '系统管理', path: '/system' },
]

const navItems = computed(() => session.menuItems ?? FALLBACK_NAV)

async function exit() {
  await session.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  position: relative;
  z-index: 1;
  min-height: 100vh;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  padding: 0 clamp(20px, 4vw, 56px);
  border-bottom: 1px solid var(--line);
  background: rgba(10, 10, 14, 0.55);
  backdrop-filter: blur(14px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  color: var(--ink);
  text-decoration: none;
  letter-spacing: 0.06em;
}

.brand .dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--acid);
  box-shadow: 0 0 18px var(--acid);
}

.links {
  display: flex;
  gap: clamp(16px, 3vw, 40px);
  font-size: 13px;
  letter-spacing: 0.14em;
  color: var(--muted);
}

.links a {
  color: var(--ink);
  text-decoration: none;
  position: relative;
  padding: 6px 0;
}

.links a.router-link-exact-active::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 1px;
  background: var(--acid);
}

.links .todo {
  cursor: not-allowed;
  opacity: 0.5;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  letter-spacing: 0.16em;
  color: var(--muted);
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 8px 16px;
}

.user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logout {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  transition: color 0.3s, border-color 0.3s;
}

.logout:hover {
  color: var(--danger);
  border-color: rgba(255, 92, 92, 0.5);
}

.body {
  padding: clamp(28px, 5vh, 60px) clamp(20px, 4vw, 56px);
}
</style>
