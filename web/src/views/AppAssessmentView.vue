<template>
  <section class="app-assessment">
    <el-button link class="back" @click="router.push('/app')">&lt; 返回我的试用期</el-button>
    <template v-if="data">
      <div class="hero">
        <div class="eyebrow">ASSESSMENT / 评估详情</div>
        <h1 class="display title">{{ data.title }}</h1>
        <div class="meta">
          <span class="stage">当前环节：<b>{{ data.currentNodeName || '—' }}</b></span>
          <span class="score">最终得分：<b>{{ data.finalScore ?? '—' }}</b></span>
          <span class="badge">{{ data.schemeTypeName }}</span>
        </div>
      </div>

      <div class="eyebrow section">CONFIRM / 环节确认</div>
      <div class="node-cards">
        <div v-for="node in data.nodes" :key="node.id" class="node-card">
          <div class="node-head">
            <span class="node-name">{{ node.nodeTypeName }}</span>
            <span class="node-status" :class="{ over: node.statusName === '已超期' }">{{ node.statusName }}</span>
          </div>
          <div class="node-meta">
            <span>{{ node.startDate || '—' }} ~ {{ node.endDate || '—' }}</span>
            <span>执行人：{{ node.executorName || '—' }}（{{ node.executorTypeName }}）</span>
          </div>
          <div v-if="node.canConfirm" class="node-ops">
            <el-button type="primary" size="small" :loading="confirming === node.id" @click="confirm(node)">
              确认{{ node.nodeTypeName }}
            </el-button>
          </div>
        </div>
        <el-empty v-if="!data.nodes.length" description="未生成环节" :image-size="60" />
      </div>

      <div class="eyebrow section">SCORES / 评估表</div>
      <div v-for="project in data.projects" :key="project.projectName" class="project">
        <div class="project-head">{{ project.projectName }}<span class="weight">权重 {{ project.weight }}</span></div>
        <el-table :data="project.metrics" size="small">
          <el-table-column prop="metricName" label="指标" min-width="140" />
          <el-table-column prop="metricValue" label="取值" min-width="110" />
          <el-table-column prop="achieved" label="判定" width="90" />
        </el-table>
      </div>
      <el-empty v-if="!data.projects.length" description="评估数据尚未生成" :image-size="60" />

      <div class="eyebrow section">RECORDS / 流程记录</div>
      <div class="records">
        <div v-for="(record, index) in data.records" :key="index" class="record-row">
          <span class="record-time">{{ record.operateTime || '' }}</span>
          <span class="record-node">{{ record.nodeTypeName }}</span>
          <span class="record-action">{{ record.actionTypeName }}</span>
          <span class="record-operator">{{ record.operatorName }}</span>
        </div>
        <el-empty v-if="!data.records.length" description="暂无流程记录" :image-size="60" />
      </div>
    </template>
    <el-empty v-else-if="!loading" description="评估数据不存在或无权限查看" />
    <div v-else class="loading"><el-skeleton :rows="8" animated /></div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmNode, fetchAssessment } from '@/api/app'
import type { AppNodeVO, AssessmentVO } from '@/api/app'

const route = useRoute()
const router = useRouter()
const data = ref<AssessmentVO | null>(null)
const loading = ref(true)
const confirming = ref<number | null>(null)

async function load() {
  loading.value = true
  try {
    data.value = await fetchAssessment(String(route.params.dataId))
  } catch {
    data.value = null
  } finally {
    loading.value = false
  }
}

async function confirm(node: AppNodeVO) {
  try {
    const { value } = await ElMessageBox.prompt(
      `确认完成「${node.nodeTypeName}」环节？可填写备注。`,
      '环节确认',
      { inputPlaceholder: '备注（可选）', confirmButtonText: '确认', cancelButtonText: '取消' },
    )
    confirming.value = node.id
    try {
      await confirmNode(String(route.params.dataId), node.id, value || undefined)
      ElMessage.success('操作成功')
      load()
    } catch {
      // 拦截器已弹错（执行人校验/状态校验）
    } finally {
      confirming.value = null
    }
  } catch {
    // 用户取消
  }
}

onMounted(load)
</script>

<style scoped>
.back {
  margin-bottom: 18px;
  color: var(--muted);
}

.hero {
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: clamp(18px, 4vw, 32px);
  background: rgba(16, 16, 23, 0.75);
}

.title {
  font-size: clamp(28px, 6vw, 44px);
  margin: 14px 0 12px;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  align-items: center;
  color: var(--muted);
  font-size: 13px;
}

.meta b {
  color: var(--ink);
}

.score b {
  color: var(--acid);
  font-size: 15px;
}

.badge {
  font-size: 11px;
  letter-spacing: 0.18em;
  color: var(--acid);
  border: 1px solid rgba(216, 255, 62, 0.4);
  border-radius: 999px;
  padding: 4px 12px;
  background: var(--acid-dim);
}

.section {
  margin: 34px 0 14px;
}

.node-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.node-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 14px 18px;
  background: rgba(16, 16, 23, 0.7);
}

.node-head {
  display: flex;
  justify-content: space-between;
}

.node-name {
  font-weight: 700;
}

.node-status {
  color: var(--acid);
  font-size: 12px;
  letter-spacing: 0.14em;
}

.node-status.over {
  color: var(--danger);
}

.node-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  color: var(--muted);
  font-size: 12px;
}

.node-ops {
  margin-top: 12px;
}

.project {
  margin-bottom: 20px;
}

.project-head {
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.weight {
  color: var(--muted);
  font-weight: 400;
  font-size: 12px;
}

.records {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 8px 18px;
  background: rgba(16, 16, 23, 0.7);
}

.record-row {
  display: flex;
  gap: 14px;
  padding: 9px 0;
  font-size: 12px;
  border-bottom: 1px dashed var(--line);
}

.record-row:last-child {
  border-bottom: none;
}

.record-time {
  color: var(--muted);
  min-width: 150px;
}

.record-node {
  min-width: 70px;
}

.record-action {
  color: var(--acid);
  min-width: 70px;
}

.record-operator {
  color: var(--muted);
}

.loading {
  padding: 40px 0;
}
</style>
