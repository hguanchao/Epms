<template>
  <div class="app-shell">
    <div class="grid-bg"></div>
    <header class="topbar">
      <RouterLink class="brand display" to="/app"><span class="dot"></span>EPMS</RouterLink>
      <span class="who">{{ session.nickname || '试用期员工' }}</span>
    </header>
    <main class="body">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
import { useSessionStore } from '@/stores/session'

const session = useSessionStore()
</script>

<style scoped>
.app-shell {
  position: relative;
  z-index: 1;
  min-height: 100vh;
}

.grid-bg {
  position: fixed;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(rgba(255, 255, 255, 0.02) 1px, transparent 1px) 0 0 / 100% 72px,
    linear-gradient(90deg, rgba(255, 255, 255, 0.02) 1px, transparent 1px) 0 0 / 72px 100%;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 clamp(16px, 4vw, 32px);
  border-bottom: 1px solid var(--line);
  background: rgba(10, 10, 14, 0.6);
  backdrop-filter: blur(12px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  color: var(--ink);
  text-decoration: none;
}

.brand .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--acid);
  box-shadow: 0 0 16px var(--acid);
}

.who {
  font-size: 12px;
  letter-spacing: 0.14em;
  color: var(--muted);
}

.body {
  max-width: 720px;
  margin: 0 auto;
  padding: clamp(18px, 4vw, 36px) clamp(16px, 4vw, 32px) 80px;
}
</style>
