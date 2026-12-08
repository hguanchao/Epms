<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 区域管理</div>
      <h1 class="display title">行政 <span class="ghost">区域</span></h1>
      <p class="desc">省市区层级字典，供门店地址与组织归属引用；叶子节点由后端 isLeaf 标识。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.keyword" size="large" placeholder="区域名称 / 编码" clearable class="kw" @change="reload" />
      <el-button v-auth="'system:region:save'" type="primary" size="large" @click="openForm()">新增区域</el-button>
    </div>

    <el-table
      :data="tree"
      v-loading="loading"
      class="table"
      size="large"
      row-key="id"
      :tree-props="{ children: 'children' }"
      default-expand-all
    >
      <el-table-column prop="name" label="名称" min-width="220" />
      <el-table-column prop="code" label="编码" width="160" />
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column label="叶子" width="80">
        <template #default="{ row }">{{ row.isLeaf ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:region:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:region:save'" link @click="openForm(undefined, row.id)">新增下级</el-button>
          <el-button v-auth="'system:region:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无区域" /></template>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑区域' : '新增区域'" width="500">
      <el-form :model="form" label-width="90">
        <el-form-item label="上级区域">
          <el-tree-select
            v-model="form.parentId"
            :data="tree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="顶级区域留空"
          />
        </el-form-item>
        <el-form-item label="编码" required>
          <el-input v-model="form.code" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteRegions, fetchRegionTree, saveRegion } from '@/api/system'
import type { RegionDTO, RegionQuery, RegionTreeVO } from '@/api/system'

const query = reactive<RegionQuery>({})
const tree = ref<RegionTreeVO[]>([])
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<RegionDTO>({})

async function reload() {
  loading.value = true
  try {
    tree.value = await fetchRegionTree(query)
  } catch {
    tree.value = []
  } finally {
    loading.value = false
  }
}

function openForm(row?: RegionTreeVO, parentId?: string) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: Number(row.id),
      parentId: row.parentId ? Number(row.parentId) : 0,
      code: row.code,
      name: row.name,
      sort: row.sort,
      status: row.status,
    })
  } else {
    Object.assign(form, { parentId: parentId ? Number(parentId) : 0, status: 1, sort: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.code || !form.name) {
    ElMessage.warning('编码与名称必填')
    return
  }
  saving.value = true
  try {
    await saveRegion(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: RegionTreeVO) {
  try {
    await ElMessageBox.confirm(`删除区域「${row.name}」？`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteRegions([Number(row.id)])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

onMounted(reload)
</script>

<style scoped>
.sys-page {
  position: relative;
  z-index: 1;
}
</style>
