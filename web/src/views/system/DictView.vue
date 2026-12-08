<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 字典管理</div>
      <h1 class="display title">数据 <span class="ghost">字典</span></h1>
      <p class="desc">两级结构：类型节点（code 唯一）与字典项（value 为实际存储值）。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.label" size="large" placeholder="名称 / 标签" clearable class="kw" @change="reload" />
      <el-input v-model="query.code" size="large" placeholder="编码" clearable class="kw" @change="reload" />
      <el-button v-auth="'system:dict:save'" type="primary" size="large" @click="openForm()">新增字典</el-button>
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
      <el-table-column prop="label" label="名称" min-width="200" />
      <el-table-column prop="code" label="编码" width="180" />
      <el-table-column prop="value" label="值" width="150" />
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:dict:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:dict:save'" link @click="openForm(undefined, row.id)">新增下级</el-button>
          <el-button v-auth="'system:dict:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无字典" /></template>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑字典' : '新增字典'" width="520">
      <el-form :model="form" label-width="90">
        <el-form-item label="上级">
          <el-tree-select
            v-model="form.parentId"
            :data="tree"
            node-key="id"
            :props="{ label: 'label', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="顶级类型留空"
          />
        </el-form-item>
        <el-form-item label="编码" required>
          <el-input v-model="form.code" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.label" />
        </el-form-item>
        <el-form-item label="值">
          <el-input v-model="form.value" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" />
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
import { deleteDicts, fetchDictTree, saveDict } from '@/api/system'
import type { DictDTO, DictQuery, DictTreeVO } from '@/api/system'

const query = reactive<DictQuery>({})
const tree = ref<DictTreeVO[]>([])
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<DictDTO>({})

async function reload() {
  loading.value = true
  try {
    tree.value = await fetchDictTree(query)
  } catch {
    tree.value = []
  } finally {
    loading.value = false
  }
}

function openForm(row?: DictTreeVO, parentId?: string) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: Number(row.id),
      parentId: row.parentId ? Number(row.parentId) : 0,
      code: row.code,
      label: row.label,
      value: row.value,
      sort: row.sort,
    })
  } else {
    Object.assign(form, { parentId: parentId ? Number(parentId) : 0, sort: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.code || !form.label) {
    ElMessage.warning('编码与名称必填')
    return
  }
  saving.value = true
  try {
    await saveDict(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: DictTreeVO) {
  try {
    await ElMessageBox.confirm(`删除字典「${row.label}」？其下级会一并删除。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteDicts([Number(row.id)])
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
