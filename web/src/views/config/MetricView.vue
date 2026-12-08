<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">CONFIG / 指标库</div>
      <h1 class="display title">指标 <span class="ghost">与评分规则</span></h1>
      <p class="desc">评估项按规则打分：满足方式 ALL 需全部条件、ANY 任一条件即得分。生成新版本不穿透已引用模板。</p>
    </div>

    <div class="filters">
      <el-tree-select
        v-model="query.categoryId"
        :data="categories"
        node-key="id"
        :props="{ label: 'categoryName', children: 'children' }"
        check-strictly
        clearable
        class="kw"
        size="large"
        placeholder="指标分类"
        @change="reload"
      />
      <el-select v-model="query.metricType" size="large" placeholder="指标类型" clearable class="kw" @change="reload">
        <el-option value="EVALUATION" label="评估项" />
        <el-option value="BONUS" label="加分项" />
        <el-option value="DEDUCTION" label="减分项" />
      </el-select>
      <el-input v-model="query.metricName" size="large" placeholder="指标名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="启用" />
        <el-option :value="0" label="停用" />
      </el-select>
      <el-button v-auth="'metric:manage'" type="primary" size="large" @click="openForm()">新增指标</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="metricName" label="指标名称" min-width="180" />
      <el-table-column prop="configKey" label="配置键" width="150" />
      <el-table-column prop="version" label="版本" width="70" />
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="row.metricType === 'EVALUATION' ? 'primary' : row.metricType === 'BONUS' ? 'success' : 'danger'" size="small">
            {{ row.metricTypeName }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="分类" width="140" />
      <el-table-column prop="scoreCap" label="分值上限" width="90" />
      <el-table-column prop="refCount" label="引用" width="70" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="170" />
      <el-table-column label="操作" width="210" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'metric:manage'" link type="primary" @click="openDetail(row)">查看</el-button>
          <el-button v-auth="'metric:manage'" link @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'metric:manage'" link type="warning" @click="toggleStatus(row)">
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button v-auth="'metric:manage'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无指标" /></template>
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

    <el-dialog v-model="formVisible" :title="form.id ? '编辑指标' : '新增指标'" width="820" top="6vh">
      <el-form :model="form" label-width="90">
        <el-form-item label="指标分类">
          <el-tree-select
            v-model="form.categoryId"
            :data="categories"
            node-key="id"
            :props="{ label: 'categoryName', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="选择分类"
          />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.metricType">
            <el-radio value="EVALUATION">评估项</el-radio>
            <el-radio value="BONUS">加分项</el-radio>
            <el-radio value="DEDUCTION">减分项</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.metricName" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.metricDesc" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="改进建议">
          <el-input v-model="form.improvementSuggestion" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>

      <div class="rules-head">
        <span class="rules-title">评分规则</span>
        <el-button size="small" type="primary" plain @click="addRule">添加规则</el-button>
      </div>
      <div v-for="(rule, ruleIndex) in form.rules" :key="ruleIndex" class="rule-card">
        <div class="rule-row">
          <span class="rule-seq">规则 {{ ruleIndex + 1 }}</span>
          <el-select v-model="rule.satisfyMode" size="small" class="mini">
            <el-option value="ALL" label="全部满足" />
            <el-option value="ANY" label="任一满足" />
          </el-select>
          <span class="rule-label">得分</span>
          <el-input-number v-model="rule.score" size="small" :min="0" :max="100" controls-position="right" class="mini-num" />
          <el-button size="small" link type="danger" @click="form.rules?.splice(ruleIndex, 1)">删除规则</el-button>
        </div>
        <div v-for="(cond, condIndex) in rule.conds" :key="condIndex" class="cond-row">
          <el-input v-model="cond.metricCode" size="small" placeholder="数据口径编码" class="cond-code" />
          <el-select v-model="cond.operator" size="small" class="cond-op" @change="onOperatorChange(cond)">
            <el-option v-for="op in OPERATORS" :key="op.value" :value="op.value" :label="op.label" />
          </el-select>
          <el-input-number
            v-if="isNumeric(cond.operator)"
            v-model="cond.thresholdNum"
            size="small"
            :controls="false"
            placeholder="阈值"
            class="cond-threshold"
          />
          <el-input v-else v-model="cond.thresholdText" size="small" placeholder="期望文本" class="cond-threshold" />
          <el-button size="small" link type="danger" @click="rule.conds.splice(condIndex, 1)">移除</el-button>
        </div>
        <el-button size="small" link type="primary" @click="addCond(rule)">+ 条件</el-button>
      </div>

      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="指标详情" size="560">
      <template v-if="detail">
        <div class="detail-head">
          <span class="display detail-name">{{ detail.metricName }}</span>
          <el-tag size="small">{{ detail.metricTypeName }}</el-tag>
        </div>
        <div class="detail-meta">
          <span>配置键 {{ detail.configKey }}</span>
          <span>版本 v{{ detail.version }}</span>
          <span>分类 {{ detail.categoryName || '—' }}</span>
          <span>分值上限 {{ detail.scoreCap }}</span>
        </div>
        <p class="detail-desc">{{ detail.metricDesc || '无描述' }}</p>
        <el-divider content-position="left">评分规则</el-divider>
        <div v-for="rule in detail.rules" :key="rule.ruleSeq" class="detail-rule">
          <div class="detail-rule-head">
            <span>规则 {{ rule.ruleSeq }} · {{ rule.satisfyModeName }} · {{ rule.score }} 分</span>
          </div>
          <div class="detail-standard">{{ rule.standardText }}</div>
          <div v-for="cond in rule.conds" :key="cond.condSeq" class="detail-cond">
            {{ cond.metricName || cond.metricCode }} {{ cond.operatorSymbol }}
            {{ cond.thresholdNum ?? cond.thresholdText }}
          </div>
        </div>
        <el-empty v-if="!detail.rules?.length" description="未配置规则" :image-size="60" />
      </template>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createMetric,
  deleteMetrics,
  fetchMetric,
  listMetricCategories,
  pageMetrics,
  updateMetric,
  updateMetricStatus,
} from '@/api/config'
import type { CategoryVO, MetricCondDTO, MetricDTO, MetricQuery, MetricRuleDTO, MetricVO } from '@/api/config'
import type { SystemPage } from '@/api/system'

const OPERATORS = [
  { value: 'GT', label: '＞ 大于', numeric: true },
  { value: 'GE', label: '≥ 大于等于', numeric: true },
  { value: 'LT', label: '＜ 小于', numeric: true },
  { value: 'LE', label: '≤ 小于等于', numeric: true },
  { value: 'EQ', label: '＝ 等于', numeric: true },
  { value: 'NE', label: '≠ 不等于', numeric: true },
  { value: 'TEXT_EQ', label: '文本等于', numeric: false },
  { value: 'TEXT_NE', label: '文本不等于', numeric: false },
]

const query = reactive<MetricQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<MetricVO>>({ records: [], total: 0, current: 1, size: 10 })
const categories = ref<CategoryVO[]>([])
const loading = ref(false)
const saving = ref(false)

const formVisible = ref(false)
const form = reactive<MetricDTO>({ metricType: 'EVALUATION', rules: [] })

const detailVisible = ref(false)
const detail = ref<MetricVO | null>(null)

function isNumeric(operator: string): boolean {
  return OPERATORS.find((item) => item.value === operator)?.numeric !== false
}

async function reload() {
  loading.value = true
  try {
    page.value = await pageMetrics(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categories.value = await listMetricCategories()
  } catch {
    categories.value = []
  }
}

function emptyCond(): MetricCondDTO {
  return { metricCode: '', operator: 'GE', thresholdNum: null }
}

function addRule() {
  form.rules = form.rules || []
  form.rules.push({ satisfyMode: 'ALL', score: 10, conds: [emptyCond()] })
}

function addCond(rule: MetricRuleDTO) {
  rule.conds.push(emptyCond())
}

function onOperatorChange(cond: MetricCondDTO) {
  if (isNumeric(cond.operator)) {
    cond.thresholdText = ''
  } else {
    cond.thresholdNum = null
  }
}

function openForm(row?: MetricVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: row.id,
      categoryId: row.categoryId,
      metricType: row.metricType,
      metricName: row.metricName,
      metricDesc: row.metricDesc,
      improvementSuggestion: row.improvementSuggestion,
      rules: (row.rules || []).map((rule) => ({
        satisfyMode: rule.satisfyMode,
        score: rule.score,
        conds: (rule.conds || []).map((cond) => ({
          metricCode: cond.metricCode,
          operator: cond.operator,
          thresholdNum: cond.thresholdNum,
          thresholdText: cond.thresholdText,
        })),
      })),
    })
  } else {
    Object.assign(form, { metricType: 'EVALUATION', rules: [] })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.metricName) {
    ElMessage.warning('指标名称必填')
    return
  }
  if ((form.rules || []).some((rule) => rule.conds.length === 0)) {
    ElMessage.warning('每条规则至少需要一个条件')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await updateMetric(form.id, form)
    } else {
      await createMetric(form)
    }
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function openDetail(row: MetricVO) {
  detailVisible.value = true
  detail.value = null
  try {
    detail.value = await fetchMetric(row.id)
  } catch {
    detailVisible.value = false
  }
}

async function toggleStatus(row: MetricVO) {
  try {
    await updateMetricStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

async function remove(row: MetricVO) {
  try {
    await ElMessageBox.confirm(`删除指标「${row.metricName}」？被模板引用时会被拒绝。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteMetrics([row.id])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

onMounted(() => {
  loadCategories()
  reload()
})
</script>

<style scoped>
.rules-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px solid var(--line);
  padding-top: 14px;
  margin: 4px 0 12px;
}

.rules-title {
  font-size: 13px;
  letter-spacing: 0.16em;
  color: var(--muted);
}

.rule-card {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 12px;
}

.rule-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.rule-seq {
  font-size: 13px;
  font-weight: 700;
}

.rule-label {
  font-size: 12px;
  color: var(--muted);
}

.mini {
  width: 120px;
}

.mini-num {
  width: 100px;
}

.cond-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.cond-code {
  width: 180px;
}

.cond-op {
  width: 150px;
}

.cond-threshold {
  width: 120px;
}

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
  margin-top: 12px;
  color: var(--muted);
  font-size: 12px;
}

.detail-desc {
  margin-top: 14px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.9;
}

.detail-rule {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 10px;
}

.detail-rule-head {
  font-size: 13px;
  font-weight: 700;
}

.detail-standard {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.8;
}

.detail-cond {
  margin-top: 6px;
  font-size: 12px;
  color: var(--muted);
}
</style>
