<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">{{ eyebrow }}</div>
      <h1 class="display title">{{ title }} <span class="ghost">分类</span></h1>
      <p class="desc">{{ desc }}</p>
    </div>

    <div class="filters">
      <el-button v-auth="perm" type="primary" size="large" @click="openForm()">新增分类</el-button>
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
      <el-table-column prop="categoryName" label="分类名称" min-width="240" />
      <el-table-column prop="level" label="层级" width="80" />
      <el-table-column prop="sortNo" label="排序" width="90" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="perm" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="perm" link @click="openForm(undefined, row.id)">新增下级</el-button>
          <el-button v-auth="perm" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无分类" /></template>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑分类' : '新增分类'" width="480">
      <el-form :model="form" label-width="90">
        <el-form-item label="上级分类">
          <el-tree-select
            v-model="form.parentId"
            :data="tree"
            node-key="id"
            :props="{ label: 'categoryName', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="顶级分类留空"
          />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.categoryName" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortNo" :min="1" :max="999" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteMetricCategory,
  deleteTemplateCategory,
  listMetricCategories,
  listTemplateCategories,
  saveMetricCategory,
  saveTemplateCategory,
} from '@/api/config'
import type { CategoryDTO, CategoryVO } from '@/api/config'

const props = defineProps<{ kind: 'metric' | 'template' }>()

const eyebrow = computed(() => (props.kind === 'metric' ? 'CONFIG / 指标分类' : 'CONFIG / 模板分类'))
const title = computed(() => (props.kind === 'metric' ? '指标' : '模板'))
const desc = computed(() =>
  props.kind === 'metric'
    ? '两级分类用于指标库归档；指标发布新版本不穿透已引用它的模板。'
    : '两级分类用于模板归档，供方案匹配时按类别筛选。',
)
const perm = computed(() => (props.kind === 'metric' ? 'metric:category' : 'template:category'))

const tree = ref<CategoryVO[]>([])
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<CategoryDTO>({})

async function reload() {
  loading.value = true
  try {
    tree.value = props.kind === 'metric'
      ? await listMetricCategories()
      : await listTemplateCategories()
  } catch {
    tree.value = []
  } finally {
    loading.value = false
  }
}

function openForm(row?: CategoryVO, parentId?: string) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: Number(row.id),
      parentId: row.parentId ? Number(row.parentId) : 0,
      categoryName: row.categoryName,
      sortNo: row.sortNo,
    })
  } else {
    Object.assign(form, { parentId: parentId ? Number(parentId) : 0, sortNo: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.categoryName) {
    ElMessage.warning('分类名称必填')
    return
  }
  saving.value = true
  try {
    if (props.kind === 'metric') {
      await saveMetricCategory(form)
    } else {
      await saveTemplateCategory(form)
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

async function remove(row: CategoryVO) {
  try {
    await ElMessageBox.confirm(`删除分类「${row.categoryName}」？存在下级或引用时会被拒绝。`, '确认删除', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    if (props.kind === 'metric') {
      await deleteMetricCategory(Number(row.id))
    } else {
      await deleteTemplateCategory(Number(row.id))
    }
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
