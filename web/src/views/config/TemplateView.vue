<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">CONFIG / 模板</div>
      <h1 class="display title">评估 <span class="ghost">模板</span></h1>
      <p class="desc">模板定义环节（目标确认/结果确认）与指标权重，方案引用模板版本；指标发版不穿透已固化模板。</p>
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
        placeholder="模板分类"
        @change="reload"
      />
      <el-input v-model="query.templateName" size="large" placeholder="模板名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="启用" />
        <el-option :value="0" label="停用" />
      </el-select>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="templateName" label="模板名称" min-width="180" />
      <el-table-column prop="templateCode" label="编码" width="140" />
      <el-table-column prop="version" label="版本" width="70" />
      <el-table-column prop="categoryName" label="分类" width="140" />
      <el-table-column prop="weightTotal" label="权重合计" width="100" />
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
          <el-button v-auth="'template:manage'" link type="primary" @click="openDetail(row)">查看</el-button>
          <el-button v-auth="'template:manage'" link type="warning" @click="toggleStatus(row)">
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button v-auth="'template:manage'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无模板" /></template>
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

    <el-drawer v-model="detailVisible" title="模板详情" size="640">
      <template v-if="detail">
        <div class="detail-head">
          <span class="display detail-name">{{ detail.templateName }}</span>
          <el-tag size="small">{{ detail.categoryName || '未分类' }}</el-tag>
        </div>
        <div class="detail-meta">
          <span>编码 {{ detail.templateCode }}</span>
          <span>版本 v{{ detail.version }}</span>
          <span>权重合计 {{ detail.weightTotal }}</span>
          <span>引用 {{ detail.refCount }}</span>
        </div>
        <p class="detail-desc">{{ detail.description || '无描述' }}</p>

        <el-divider content-position="left">环节</el-divider>
        <el-table :data="detail.nodes" size="small">
          <el-table-column prop="sortNo" label="序" width="50" />
          <el-table-column prop="nodeTypeName" label="环节" width="100" />
          <el-table-column prop="executorTypeName" label="执行人类型" width="110" />
          <el-table-column prop="executorName" label="指定执行人" min-width="110" />
          <el-table-column label="通知对象" min-width="150">
            <template #default="{ row }">{{ (row.notifyTargetNames || []).join('、') || '—' }}</template>
          </el-table-column>
          <template #empty><el-empty description="未配置环节" :image-size="60" /></template>
        </el-table>

        <el-divider content-position="left">指标</el-divider>
        <el-table :data="detail.metrics" size="small">
          <el-table-column prop="sortNo" label="序" width="50" />
          <el-table-column prop="metricName" label="指标" min-width="140" />
          <el-table-column prop="metricTypeName" label="类型" width="90" />
          <el-table-column prop="weight" label="权重" width="80" />
          <el-table-column prop="scoreCap" label="分值上限" width="90" />
          <el-table-column prop="standardText" label="标准" min-width="180" />
          <template #empty><el-empty description="未配置指标" :image-size="60" /></template>
        </el-table>
      </template>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteTemplates,
  fetchTemplate,
  listTemplateCategories,
  pageTemplates,
  updateTemplateStatus,
} from '@/api/config'
import type { CategoryVO, TemplateQuery, TemplateVO } from '@/api/config'
import type { SystemPage } from '@/api/system'

const query = reactive<TemplateQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<TemplateVO>>({ records: [], total: 0, current: 1, size: 10 })
const categories = ref<CategoryVO[]>([])
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref<TemplateVO | null>(null)

async function reload() {
  loading.value = true
  try {
    page.value = await pageTemplates(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categories.value = await listTemplateCategories()
  } catch {
    categories.value = []
  }
}

async function openDetail(row: TemplateVO) {
  detailVisible.value = true
  detail.value = null
  try {
    detail.value = await fetchTemplate(row.id)
  } catch {
    detailVisible.value = false
  }
}

async function toggleStatus(row: TemplateVO) {
  try {
    await updateTemplateStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

async function remove(row: TemplateVO) {
  try {
    await ElMessageBox.confirm(`删除模板「${row.templateName}」？被方案引用时会被拒绝。`, '确认删除', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteTemplates([row.id])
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
</style>
