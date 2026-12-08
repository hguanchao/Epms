<template>
  <section class="app-home">
    <template v-if="data">
      <div class="hero">
        <div class="eyebrow">MY PROBATION / 我的试用期</div>
        <h1 class="display name">{{ data.empName }}</h1>
        <div class="scheme">{{ data.schemeName || '—' }}<span class="badge">{{ data.probationStatusName }}</span></div>
        <div class="meta">
          <span>预计转正 {{ data.expectedRegularDate || '—' }}</span>
          <span v-if="data.applyDays !== null" class="days">距转正 {{ data.applyDays }} 天</span>
        </div>
        <p v-if="data.tip" class="tip">{{ data.tip }}</p>
        <el-button
          v-if="data.dataId"
          type="primary"
          class="cta"
          @click="router.push(`/app/assessment/${data.dataId}`)"
        >
          查看评估详情
        </el-button>
      </div>

      <div class="tabs">
        <button
          v-for="tab in tabItems"
          :key="tab.code"
          class="tab"
          :class="{ active: activeTab === tab.code }"
          @click="activeTab = tab.code"
        >
          {{ tab.label }}
        </button>
      </div>

      <template v-if="activeTab === 'STANDARD'">
        <div v-for="row in data.standards" :key="row.seqNo" class="std-row">
          <span class="std-seq">{{ String(row.seqNo ?? '').padStart(2, '0') }}</span>
          <span class="std-text">{{ row.standardText }}</span>
          <span class="std-state" :class="{ done: row.achieved }">{{ row.achieveStatusName }}</span>
        </div>
        <el-empty v-if="!data.standards.length" description="暂无转正标准" :image-size="60" />
      </template>

      <template v-else>
        <div v-for="item in visibleItems" :key="item.id" class="item-card">
          <div class="item-head">
            <span class="item-name">{{ item.itemTypeName }}</span>
            <span class="item-status">{{ item.itemStatusName }}</span>
          </div>
          <div class="item-meta">
            <span>{{ item.startDate || '—' }} ~ {{ item.endDate || '—' }}</span>
            <span v-if="item.executorNames.length">执行人：{{ item.executorNames.join('、') }}</span>
          </div>
          <div class="node-list">
            <div v-for="node in item.nodes" :key="node.id" class="node-row">
              <span class="node-dot" :class="dotClass(node)"></span>
              <span class="node-name">{{ node.nodeTypeName }}</span>
              <span class="node-status">{{ node.statusName }}</span>
              <span class="node-date">{{ node.endDate || '' }}</span>
            </div>
          </div>
        </div>
        <el-empty v-if="!visibleItems.length" description="该分类下暂无事项" :image-size="60" />
      </template>
    </template>
    <el-empty v-else-if="!loading" description="当前账号没有试用期数据" />
    <div v-else class="loading"><el-skeleton :rows="6" animated /></div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchMyProbation } from '@/api/app'
import type { AppItemVO, AppNodeVO, MyProbationVO } from '@/api/app'

const router = useRouter()
const data = ref<MyProbationVO | null>(null)
const loading = ref(true)
const activeTab = ref('STANDARD')

/** tab 编码 → 文案（与后端 buildTabs 一致） */
const TAB_LABELS: Record<string, string> = {
  STANDARD: '转正标准',
  ASSESS: '试用期评估',
  MENTOR: '带教计划',
  STORE: '门店学习',
}

/** tab 编码 → 事项类型（ItemTypeEnum 名） */
const TAB_ITEM_TYPE: Record<string, string> = {
  ASSESS: 'ASSESSMENT',
  MENTOR: 'MENTOR_PLAN',
  STORE: 'STORE_STUDY',
}

const tabItems = computed(() =>
  (data.value?.tabs || []).map((code) => ({ code, label: TAB_LABELS[code] || code })),
)

const visibleItems = computed<AppItemVO[]>(() => {
  if (!data.value || activeTab.value === 'STANDARD') {
    return []
  }
  const type = TAB_ITEM_TYPE[activeTab.value]
  return data.value.items.filter((item) => item.itemType === type)
})

const doneStatuses = computed(() => new Set(['已完成', '已终止']))

function dotClass(node: AppNodeVO): string {
  if (doneStatuses.value.has(node.statusName)) {
    return 'done'
  }
  if (node.statusName === '已超期') {
    return 'over'
  }
  if (node.statusName === '进行中') {
    return 'doing'
  }
  return ''
}

onMounted(async () => {
  try {
    data.value = await fetchMyProbation()
    if (data.value?.defaultTab) {
      activeTab.value = data.value.defaultTab
    }
  } catch {
    // 拦截器已弹错；空态兜底
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.hero {
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: clamp(20px, 4vw, 36px);
  background: rgba(16, 16, 23, 0.75);
  margin-bottom: 26px;
}

.name {
  font-size: clamp(38px, 9vw, 64px);
  margin: 16px 0 10px;
}

.scheme {
  font-size: 15px;
  color: var(--ink);
  display: flex;
  align-items: center;
  gap: 12px;
}

.badge {
  font-size: 11px;
  letter-spacing: 0.2em;
  color: var(--acid);
  border: 1px solid rgba(216, 255, 62, 0.4);
  border-radius: 999px;
  padding: 4px 12px;
  background: var(--acid-dim);
}

.meta {
  display: flex;
  gap: 20px;
  margin-top: 14px;
  color: var(--muted);
  font-size: 13px;
}

.days {
  color: var(--acid);
}

.tip {
  margin-top: 14px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.9;
}

.cta {
  margin-top: 22px;
}

.tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 6px;
  margin-bottom: 20px;
  border-bottom: 1px solid var(--line);
}

.tab {
  flex-shrink: 0;
  background: none;
  border: none;
  color: var(--muted);
  font-size: 13px;
  letter-spacing: 0.12em;
  padding: 10px 14px;
  cursor: pointer;
  border-bottom: 2px solid transparent;
}

.tab.active {
  color: var(--ink);
  border-bottom-color: var(--acid);
}

.std-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: rgba(16, 16, 23, 0.7);
  margin-bottom: 12px;
}

.std-seq {
  font-family: var(--font-display);
  font-size: 20px;
  color: var(--muted);
  line-height: 1.2;
}

.std-text {
  flex: 1;
  font-size: 13px;
  line-height: 1.8;
}

.std-state {
  flex-shrink: 0;
  font-size: 11px;
  letter-spacing: 0.1em;
  color: var(--muted);
}

.std-state.done {
  color: var(--acid);
}

.item-card {
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 18px 20px;
  margin-bottom: 16px;
  background: rgba(16, 16, 23, 0.7);
}

.item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.item-name {
  font-weight: 700;
  font-size: 15px;
}

.item-status {
  font-size: 11px;
  letter-spacing: 0.16em;
  color: var(--acid);
}

.item-meta {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
  color: var(--muted);
  font-size: 12px;
}

.node-list {
  margin-top: 14px;
  border-top: 1px dashed var(--line);
  padding-top: 12px;
}

.node-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 0;
  font-size: 12px;
  color: var(--el-text-color-regular);
}

.node-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--muted);
}

.node-dot.doing {
  background: var(--acid);
  box-shadow: 0 0 10px var(--acid);
}

.node-dot.over {
  background: var(--danger);
}

.node-dot.done {
  background: rgba(216, 255, 62, 0.4);
}

.node-name {
  min-width: 70px;
}

.node-status {
  flex: 1;
  color: var(--muted);
}

.node-date {
  color: var(--muted);
}

.loading {
  padding: 40px 0;
}
</style>
