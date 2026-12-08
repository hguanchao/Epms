<template>
  <div class="config-layout">
    <aside class="side">
      <div class="eyebrow">CONFIG / 配置管理</div>
      <nav class="nav">
        <RouterLink
          v-for="item in items"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          active-class="active"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
    </aside>
    <div class="content">
      <RouterView />
    </div>
  </div>
</template>

<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'

const items = [
  { label: '指标分类', path: '/config/metric-categories' },
  { label: '指标库', path: '/config/metrics' },
  { label: '模板分类', path: '/config/template-categories' },
  { label: '模板', path: '/config/templates' },
  { label: '方案', path: '/config/schemes' },
]
</script>

<style scoped>
.config-layout {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 190px minmax(0, 1fr);
  gap: 28px;
  align-items: start;
}

.side {
  position: sticky;
  top: 96px;
  border-right: 1px solid var(--line);
  padding-right: 18px;
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 18px;
}

.nav-item {
  padding: 9px 12px;
  border-radius: 8px;
  color: var(--muted);
  font-size: 13px;
  letter-spacing: 0.08em;
  text-decoration: none;
  border: 1px solid transparent;
}

.nav-item:hover {
  color: var(--ink);
}

.nav-item.active {
  color: var(--ink);
  border-color: var(--line);
  background: rgba(255, 255, 255, 0.04);
}

.content {
  min-width: 0;
}

@media (max-width: 900px) {
  .config-layout {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
    border-right: none;
    border-bottom: 1px solid var(--line);
    padding: 0 0 14px;
  }

  .nav {
    flex-direction: row;
    overflow-x: auto;
  }

  .nav-item {
    flex-shrink: 0;
  }
}
</style>
