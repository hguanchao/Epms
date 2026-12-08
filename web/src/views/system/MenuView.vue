<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 菜单管理</div>
      <h1 class="display title">菜单 <span class="ghost">与权限码</span></h1>
      <p class="desc">目录、菜单、按钮共同构成权限树。perms 为空表示仅展示，按钮行的 perms 与后端注解一一对应。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.name" size="large" placeholder="菜单名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.type" size="large" placeholder="类型" clearable class="kw" @change="reload">
        <el-option :value="0" label="目录" />
        <el-option :value="1" label="菜单" />
        <el-option :value="2" label="按钮" />
      </el-select>
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="正常" />
        <el-option :value="0" label="停用" />
      </el-select>
      <el-button v-auth="'system:menu:save'" type="primary" size="large" @click="openForm()">新增菜单</el-button>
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
      <el-table-column prop="name" label="名称" min-width="200" />
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="row.type === 0 ? 'warning' : row.type === 1 ? 'primary' : 'info'" size="small">
            {{ typeName(row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="path" label="路由" min-width="150" />
      <el-table-column prop="perms" label="权限码" min-width="200" />
      <el-table-column label="显示" width="80">
        <template #default="{ row }">{{ row.isShow === 1 ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="70" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:menu:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:menu:save'" link @click="openForm(undefined, row.id)">新增下级</el-button>
          <el-button v-auth="'system:menu:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无菜单" /></template>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="600">
      <el-form :model="form" label-width="100">
        <el-form-item label="上级">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="顶级节点留空"
          />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio :value="0">目录</el-radio>
            <el-radio :value="1">菜单</el-radio>
            <el-radio :value="2">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.type !== 2" label="路由">
          <el-input v-model="form.path" placeholder="如 /system/roles" />
        </el-form-item>
        <el-form-item v-if="form.type === 1" label="组件">
          <el-input v-model="form.component" placeholder="如 views/system/RoleView" />
        </el-form-item>
        <el-form-item v-if="form.type !== 0" label="权限码">
          <el-input v-model="form.perms" placeholder="如 system:role:pageList" />
        </el-form-item>
        <el-form-item v-if="form.type !== 2" label="图标">
          <el-input v-model="form.icon" placeholder="Lucide 图标名，可空" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" />
        </el-form-item>
        <el-form-item v-if="form.type !== 2" label="显示">
          <el-radio-group v-model="form.isShow">
            <el-radio :value="1">显示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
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
import { deleteMenus, fetchMenuTree, saveMenu } from '@/api/system'
import type { MenuDTO, MenuQuery, MenuTreeVO } from '@/api/system'

const query = reactive<MenuQuery>({})
const tree = ref<MenuTreeVO[]>([])
const loading = ref(false)
const saving = ref(false)

const formVisible = ref(false)
const form = reactive<MenuDTO>({})
const parentOptions = ref<MenuTreeVO[]>([])

function typeName(type: number): string {
  return type === 0 ? '目录' : type === 1 ? '菜单' : '按钮'
}

async function reload() {
  loading.value = true
  try {
    tree.value = await fetchMenuTree(query)
    parentOptions.value = tree.value
  } catch {
    tree.value = []
  } finally {
    loading.value = false
  }
}

function openForm(row?: MenuTreeVO, parentId?: string) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: Number(row.id),
      parentId: row.parentId ? Number(row.parentId) : 0,
      name: row.name,
      type: row.type,
      icon: row.icon,
      path: row.path,
      component: row.component,
      perms: row.perms,
      isShow: row.isShow,
      isFrame: row.isFrame,
      isCache: row.isCache,
      status: row.status,
      sort: row.sort,
    })
  } else {
    Object.assign(form, { type: 1, parentId: parentId ? Number(parentId) : 0, status: 1, isShow: 1, sort: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.name) {
    ElMessage.warning('名称必填')
    return
  }
  saving.value = true
  try {
    await saveMenu(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: MenuTreeVO) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」？其下级与角色授权会一并清除。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteMenus([Number(row.id)])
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
