<template>
  <div class="system-layout">
    <aside class="side">
      <div class="eyebrow">SYSTEM / 系统管理</div>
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
  { label: '角色管理', path: '/system/roles' },
  { label: '用户管理', path: '/system/users' },
  { label: '菜单管理', path: '/system/menus' },
  { label: '部门管理', path: '/system/depts' },
  { label: '岗位管理', path: '/system/posts' },
  { label: '字典管理', path: '/system/dicts' },
  { label: '租户管理', path: '/system/tenants' },
  { label: '区域管理', path: '/system/regions' },
  { label: '参数配置', path: '/system/configs' },
]
</script>

<style scoped>
.system-layout {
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
  .system-layout {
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
