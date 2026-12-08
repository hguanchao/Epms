<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 角色管理</div>
      <h1 class="display title">角色 <span class="ghost">与权限</span></h1>
      <p class="desc">角色决定能看到哪些菜单与按钮。授权菜单、数据范围属于提权操作，仅超管可执行。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.code" size="large" placeholder="角色编码" clearable class="kw" @change="reload" />
      <el-input v-model="query.name" size="large" placeholder="角色名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="正常" />
        <el-option :value="0" label="停用" />
      </el-select>
      <el-button v-auth="'system:role:save'" type="primary" size="large" @click="openForm()">新增角色</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="code" label="角色编码" width="150" />
      <el-table-column prop="name" label="角色名称" min-width="160" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column prop="remark" label="备注" min-width="180" />
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:role:authorizeMenu'" link type="primary" @click="openMenus(row)">菜单权限</el-button>
          <el-button v-auth="'system:role:authorizeDataScope'" link type="primary" @click="openScope(row)">数据范围</el-button>
          <el-button v-auth="'system:role:save'" link @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:role:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无角色" /></template>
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

    <el-dialog v-model="formVisible" :title="form.id ? '编辑角色' : '新增角色'" width="460">
      <el-form :model="form" label-width="90">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.code" placeholder="如 EPMS_HRBP" />
        </el-form-item>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.name" placeholder="如 试用期 HRBP" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="menuVisible" title="菜单权限" width="560">
      <p class="dialog-tip">勾选该角色可访问的菜单与按钮，父级菜单会自动带上半选状态。</p>
      <el-tree
        ref="menuTreeRef"
        v-loading="menuLoading"
        :data="menuTree"
        node-key="id"
        show-checkbox
        default-expand-all
        :props="{ label: 'name', children: 'children' }"
        class="tree-box"
      >
        <template #default="{ data }">
          <span>{{ data.name }}</span>
          <span v-if="data.perms" class="perms">{{ data.perms }}</span>
        </template>
      </el-tree>
      <template #footer>
        <el-button @click="menuVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitMenus">保存授权</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="scopeVisible" title="数据范围" width="520">
      <el-form label-width="90">
        <el-form-item label="范围">
          <el-select v-model="form2.dataScope" class="full">
            <el-option v-for="item in SCOPE_OPTIONS" :key="item.value" :value="item.value" :label="item.label" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form2.dataScope === 2" label="自定义部门">
          <el-tree
            ref="deptTreeRef"
            v-loading="deptLoading"
            :data="deptTree"
            node-key="id"
            show-checkbox
            default-expand-all
            :props="{ label: 'name', children: 'children' }"
            class="tree-box"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scopeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitScope">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ElTree } from 'element-plus'
import {
  authorizeRoleDataScope,
  authorizeRoleMenu,
  deleteRoles,
  fetchDeptTree,
  fetchMenuTree,
  fetchRoleDataScope,
  fetchRoleMenus,
  pageRoles,
  saveRole,
} from '@/api/system'
import type { DeptTreeVO, MenuTreeVO, RoleDTO, RoleQuery, RoleVO, SystemPage } from '@/api/system'

const SCOPE_OPTIONS = [
  { value: 1, label: '全部数据' },
  { value: 2, label: '自定义部门' },
  { value: 3, label: '本部门' },
  { value: 4, label: '本部门及以下' },
  { value: 5, label: '仅本人' },
]

const query = reactive<RoleQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<RoleVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const saving = ref(false)

const formVisible = ref(false)
const form = reactive<RoleDTO>({})
const menuVisible = ref(false)
const menuLoading = ref(false)
const menuTree = ref<MenuTreeVO[]>([])
const menuTreeRef = ref<InstanceType<typeof ElTree>>()
const currentRoleId = ref<number | null>(null)

const scopeVisible = ref(false)
const deptLoading = ref(false)
const deptTree = ref<DeptTreeVO[]>([])
const deptTreeRef = ref<InstanceType<typeof ElTree>>()
const form2 = reactive<{ dataScope: number }>({ dataScope: 1 })

async function reload() {
  loading.value = true
  try {
    page.value = await pageRoles(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function openForm(row?: RoleVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: row.id,
      code: row.code,
      name: row.name,
      status: row.status,
      sort: row.sort,
      remark: row.remark,
    })
  } else {
    Object.assign(form, { status: 1, sort: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.code || !form.name) {
    ElMessage.warning('角色编码与名称必填')
    return
  }
  saving.value = true
  try {
    await saveRole(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: RoleVO) {
  try {
    await ElMessageBox.confirm(`删除角色「${row.name}」？已授出的权限将一并解除。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteRoles([row.id])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

async function openMenus(row: RoleVO) {
  currentRoleId.value = row.id
  menuVisible.value = true
  menuLoading.value = true
  try {
    const [tree, granted] = await Promise.all([fetchMenuTree(), fetchRoleMenus(row.id)])
    menuTree.value = tree
    await nextTick()
    menuTreeRef.value?.setCheckedKeys(granted.map((item) => item.id), false)
  } catch {
    menuTree.value = []
  } finally {
    menuLoading.value = false
  }
}

async function submitMenus() {
  if (!currentRoleId.value || !menuTreeRef.value) {
    return
  }
  // 半选父节点也要写入：否则子菜单能进但父目录不在菜单树里
  const checked = menuTreeRef.value.getCheckedKeys(false) as string[]
  const half = menuTreeRef.value.getHalfCheckedKeys() as string[]
  saving.value = true
  try {
    await authorizeRoleMenu({
      authorizeIds: [...checked, ...half].map(Number),
      authorizedIds: [currentRoleId.value],
    })
    ElMessage.success('菜单授权已保存')
    menuVisible.value = false
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function openScope(row: RoleVO) {
  currentRoleId.value = row.id
  scopeVisible.value = true
  form2.dataScope = row.dataScope || 1
  deptLoading.value = true
  try {
    const [detail, tree] = await Promise.all([fetchRoleDataScope(row.id), fetchDeptTree()])
    deptTree.value = tree
    form2.dataScope = detail?.dataScope || 1
    await nextTick()
    deptTreeRef.value?.setCheckedKeys((detail?.deptIds || []).map(String), false)
  } catch {
    deptTree.value = []
  } finally {
    deptLoading.value = false
  }
}

async function submitScope() {
  if (!currentRoleId.value) {
    return
  }
  const deptIds = form2.dataScope === 2 && deptTreeRef.value
    ? (deptTreeRef.value.getCheckedKeys(false) as string[]).map(Number)
    : []
  saving.value = true
  try {
    await authorizeRoleDataScope(currentRoleId.value, form2.dataScope, deptIds)
    ElMessage.success('数据范围已保存')
    scopeVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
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
