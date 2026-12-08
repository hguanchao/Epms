<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">CONFIG / 方案</div>
      <h1 class="display title">试用期 <span class="ghost">方案</span></h1>
      <p class="desc">方案由范围、环节时间、转正标准与传值映射组成，按优先级匹配员工；发布新版本不影响已固化的员工档案。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.schemeName" size="large" placeholder="方案名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.schemeType" size="large" placeholder="方案类型" clearable class="kw" @change="reload">
        <el-option value="PROBATION" label="试用期转正" />
        <el-option value="INTERN" label="实习生通过考核期" />
      </el-select>
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="启用" />
        <el-option :value="0" label="停用" />
      </el-select>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="schemeName" label="方案名称" min-width="180" />
      <el-table-column prop="schemeCode" label="编码" width="140" />
      <el-table-column prop="version" label="版本" width="70" />
      <el-table-column prop="schemeTypeName" label="类型" width="150" />
      <el-table-column prop="priority" label="优先级" width="80" />
      <el-table-column prop="templateName" label="模板" min-width="150" />
      <el-table-column label="评估" width="80">
        <template #default="{ row }">{{ row.assessEnabled === 1 ? '启用' : '不涉及' }}</template>
      </el-table-column>
      <el-table-column prop="refCount" label="引用" width="70" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'scheme:manage'" link type="primary" @click="openDetail(row)">查看</el-button>
          <el-button v-auth="'scheme:manage'" link type="warning" @click="toggleStatus(row)">
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button v-auth="'scheme:manage'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无方案" /></template>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="page.total"
      :current-page="page.current"
      :page-size="page.size"
      :page-sizes="[10, 20, 50]"
      @current-change="(p: number) => { query.current = p; reload() }"
      @size-change="(s: number) => { query.size = s; reload() }"
    />

    <el-drawer v-model="detailVisible" title="方案详情" size="680">
      <template v-if="detail">
        <div class="detail-head">
          <span class="display detail-name">{{ detail.schemeName }}</span>
          <el-tag size="small">{{ detail.schemeTypeName }}</el-tag>
        </div>
        <div class="detail-meta">
          <span>编码 {{ detail.schemeCode }}</span>
          <span>版本 v{{ detail.version }}</span>
          <span>优先级 {{ detail.priority }}</span>
          <span>提前 {{ detail.applyDays }} 天发起</span>
          <span>通过满 {{ detail.passMonths }} 个月</span>
        </div>
        <div class="detail-meta">
          <span>领航员 {{ detail.navigatorModeName }} / {{ detail.navigatorTypeName }}</span>
          <span>模板 {{ detail.templateName || '—' }}</span>
          <span>AI 评价 {{ detail.aiEvalEnabled === 1 ? '开启' : '关闭' }}</span>
        </div>

        <el-divider content-position="left">适用范围</el-divider>
        <div v-for="scope in detail.scopes" :key="scope.scopeType" class="scope-row">
          <span class="scope-type">{{ scope.scopeTypeName }}</span>
          <span class="scope-values">{{ (scope.valueNames || []).join('、') || '—' }}</span>
        </div>
        <el-empty v-if="!detail.scopes?.length" description="未配置范围" :image-size="60" />

        <el-divider content-position="left">环节时间（相对预计转正日）</el-divider>
        <el-table :data="detail.nodeTimes" size="small">
          <el-table-column prop="nodeTypeName" label="环节" width="110" />
          <el-table-column prop="offsetBase" label="基准" width="80">
            <template #default="{ row }">{{ row.offsetBase === 1 ? '转正日' : '其他' }}</template>
          </el-table-column>
          <el-table-column prop="startOffset" label="开始偏移（天）" width="130" />
          <el-table-column prop="endOffset" label="结束偏移（天）" width="130" />
          <el-table-column label="提醒" width="80">
            <template #default="{ row }">{{ row.remindEnabled === 1 ? '开' : '关' }}</template>
          </el-table-column>
          <template #empty><el-empty description="未配置环节时间" :image-size="60" /></template>
        </el-table>

        <el-divider content-position="left">转正标准</el-divider>
        <div v-for="standard in detail.standards" :key="standard.id" class="standard-row">
          <div class="standard-head">
            <span>标准 {{ standard.seqNo }} · {{ standard.satisfyModeName }}</span>
          </div>
          <div class="standard-text">{{ standard.standardText }}</div>
          <div v-for="cond in standard.conds" :key="cond.condSeq" class="cond-text">
            {{ cond.metricName || cond.metricCode }} {{ cond.operatorSymbol }}
            {{ cond.thresholdNum ?? cond.thresholdText }}
          </div>
        </div>
        <el-empty v-if="!detail.standards?.length" description="未配置标准" :image-size="60" />

        <el-divider content-position="left">传值映射</el-divider>
        <el-table :data="detail.valueMaps" size="small">
          <el-table-column prop="metricName" label="指标" min-width="140" />
          <el-table-column prop="baseFieldName" label="基座字段" min-width="160" />
          <template #empty><el-empty description="未配置传值映射" :image-size="60" /></template>
        </el-table>
      </template>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteSchemes, fetchScheme, pageSchemes, updateSchemeStatus } from '@/api/config'
import type { SchemeQuery, SchemeVO } from '@/api/config'
import type { SystemPage } from '@/api/system'

const query = reactive<SchemeQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<SchemeVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref<SchemeVO | null>(null)

async function reload() {
  loading.value = true
  try {
    page.value = await pageSchemes(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

async function openDetail(row: SchemeVO) {
  detailVisible.value = true
  detail.value = null
  try {
    detail.value = await fetchScheme(row.id)
  } catch {
    detailVisible.value = false
  }
}

async function toggleStatus(row: SchemeVO) {
  try {
    await updateSchemeStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

async function remove(row: SchemeVO) {
  try {
    await ElMessageBox.confirm(`删除方案「${row.schemeName}」？存在员工引用时会被拒绝。`, '确认删除', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteSchemes([row.id])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

onMounted(reload)
</script>

<style scoped>
.detail-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.detail-name {
  font-size: 26px;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 10px;
  color: var(--muted);
  font-size: 12px;
}

.scope-row {
  display: flex;
  gap: 14px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
}

.scope-type {
  min-width: 110px;
  color: var(--muted);
}

.scope-values {
  flex: 1;
}

.standard-row {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 10px;
}

.standard-head {
  font-size: 13px;
  font-weight: 700;
}

.standard-text {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.8;
}

.cond-text {
  margin-top: 5px;
  font-size: 12px;
  color: var(--muted);
}
</style>
