<template>
  <div>
    <PageHeader
      title="角色管理"
      subtitle="维护后台和用户端角色，用于用户分配与菜单权限控制"
    />

    <div class="flex items-center justify-between mb-4 mt-6">
      <div class="flex flex-wrap items-center gap-2">
        <Button variant="outline" class="h-[38px]" @click="loadRoles">
          <RefreshCw class="w-4 h-4 mr-1" />刷新
        </Button>
      </div>
      <div class="flex items-center gap-2">
        <Button class="h-[38px]" @click="openEditor()">
          <Plus class="w-4 h-4 mr-1" />新增角色
        </Button>
      </div>
    </div>

    <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden">
      <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
        <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
      </div>
      <div v-else>
        <table class="w-full text-sm text-gray-700">
          <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
            <tr>
              <th class="py-4 px-6 text-left w-[18%]">角色名称</th>
              <th class="py-4 px-4 w-[18%]">角色编码</th>
              <th class="py-4 px-4 w-[12%]">角色等级</th>
              <th class="py-4 px-4 w-[18%]">默认入口</th>
              <th class="py-4 px-4 w-[12%]">状态</th>
              <th class="py-4 px-4 w-[12%]">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in roles" :key="row.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
              <td class="py-4 px-6 text-left font-medium">{{ row.role_name }}</td>
              <td class="py-4 px-4 font-mono text-xs text-muted-foreground">{{ row.role_code }}</td>
              <td class="py-4 px-4">
                <Badge variant="outline">{{ row.role_level ?? '-' }}</Badge>
              </td>
              <td class="py-4 px-4 text-muted-foreground">{{ row.default_route || '-' }}</td>
              <td class="py-4 px-4">
                <span
                  class="inline-flex items-center h-[26px] px-[10px] rounded-full text-xs font-bold"
                  :class="row.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : 'bg-[#fff1d9] text-[#f09600]'"
                >
                  {{ row.status === 1 ? '启用' : '停用' }}
                </span>
              </td>
              <td class="py-4 px-4">
                <div class="flex justify-center gap-2">
                  <Button variant="outline" size="icon-sm" title="编辑" @click="openEditor(row)">
                    <Pencil class="w-4 h-4" />
                  </Button>
                  <Button variant="outline" size="icon-sm" title="权限配置" @click="openPermissionEditor(row)">
                    <ShieldCheck class="w-4 h-4" />
                  </Button>
                  <Button variant="outline" size="icon-sm" title="停用" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" @click="removeRole(row)">
                    <Trash2 class="w-4 h-4" />
                  </Button>
                </div>
              </td>
            </tr>
            <tr v-if="!roles.length">
              <td colspan="6" class="py-12 text-center text-muted-foreground">暂无数据</td>
            </tr>
          </tbody>
        </table>
        <div class="flex items-center justify-between p-4 border-t bg-white">
          <div class="text-sm text-muted-foreground min-w-[120px]">
            共 {{ total }} 条
          </div>
          <div class="flex-1 flex items-center justify-center gap-2">
            <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(pageNo - 1)" :disabled="pageNo <= 1">
              <ChevronLeft class="w-4 h-4" />
            </Button>
            <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
            <Input 
              v-model="jumpPage" 
              class="w-14 h-8 text-center px-1" 
              @keyup.enter="handleJumpPage" 
              @blur="handleJumpPage" 
            />
            <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ totalPages }} 页</span>
            <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(pageNo + 1)" :disabled="pageNo >= totalPages">
              <ChevronRight class="w-4 h-4" />
            </Button>
          </div>
          <div class="flex items-center space-x-2 min-w-[120px] justify-end">
            <span class="text-sm text-muted-foreground">显示条数</span>
            <Select :model-value="String(pageSize)" @update:model-value="onPageSizeChange">
              <SelectTrigger class="w-[100px] h-8">
                <SelectValue placeholder="10条/页" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="'10'">10条/页</SelectItem>
                <SelectItem :value="'20'">20条/页</SelectItem>
                <SelectItem :value="'50'">50条/页</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>
      </div>
    </div>

    <Dialog v-model:open="editorVisible">
      <DialogContent class="sm:max-w-[520px]">
        <DialogHeader>
          <DialogTitle>{{ editingRoleId ? '编辑角色' : '新增角色' }}</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 py-2">
          <div class="grid gap-2">
            <Label>角色名称 <span class="text-red-500">*</span></Label>
            <Input v-model="form.role_name" maxlength="40" placeholder="例如：驻县教师" />
          </div>
          <div class="grid gap-2">
            <Label>角色编码 <span class="text-red-500">*</span></Label>
            <Input
              v-model="form.role_code"
              maxlength="50"
              placeholder="例如：TEACHER"
              :disabled="Boolean(editingRoleId)"
            />
          </div>
          <div class="grid gap-2">
            <Label>角色等级</Label>
            <Input v-model.number="form.role_level" type="number" min="1" max="999" step="1" />
          </div>
          <div class="grid gap-2">
            <Label>状态</Label>
            <RadioGroup v-model="form.status" class="flex gap-4">
              <div class="flex items-center gap-2">
                <RadioGroupItem :value="1" id="roles-status-1" />
                <Label for="roles-status-1">启用</Label>
              </div>
              <div class="flex items-center gap-2">
                <RadioGroupItem :value="0" id="roles-status-0" />
                <Label for="roles-status-0">停用</Label>
              </div>
            </RadioGroup>
          </div>
          <div class="grid gap-2">
            <Label>说明</Label>
            <textarea
              v-model="form.description"
              class="flex w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              rows="4"
              maxlength="200"
              placeholder="说明角色职责或适用对象"
            />
            <span class="text-xs text-muted-foreground text-right">{{ (form.description || '').length }}/200</span>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="editorVisible = false">取消</Button>
          <Button :disabled="saving" @click="saveRole">
            <Loader2 v-if="saving" class="w-4 h-4 animate-spin mr-1" />
            保存
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

    <Dialog v-model:open="permissionDialogVisible">
      <DialogContent class="sm:max-w-[720px]">
        <DialogHeader>
          <DialogTitle>权限配置：{{ permissionRole?.role_name || '-' }}</DialogTitle>
        </DialogHeader>
        <div class="max-h-[520px] overflow-y-auto rounded-lg border">
          <div v-if="permissionLoading" class="flex items-center justify-center py-16 text-muted-foreground">
            <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
          </div>
          <div v-else>
            <label
              v-for="row in permissionRows"
              :key="row.permission.id"
              class="permission-row"
              :style="{ paddingLeft: `${16 + row.level * 24}px` }"
            >
              <Checkbox
                :checked="selectedPermissionIds.includes(row.permission.id)"
                @update:checked="togglePermission(row.permission, Boolean($event))"
              />
              <span class="permission-name">{{ row.permission.permission_name }}</span>
              <span class="permission-code">{{ row.permission.permission_code }}</span>
            </label>
            <div v-if="!permissionRows.length" class="py-12 text-center text-muted-foreground">
              暂无权限数据
            </div>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="permissionDialogVisible = false">取消</Button>
          <Button :disabled="permissionSaving" @click="savePermissions">
            <Loader2 v-if="permissionSaving" class="w-4 h-4 animate-spin mr-1" />
            保存权限
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Loader2, RefreshCw, Plus, Pencil, Trash2, ChevronLeft, ChevronRight, ShieldCheck } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import { adminFoundationApi, type PermissionInfo, type RoleInfo, type RoleRequest } from '@/api/adminFoundation'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Checkbox } from '@/components/ui/checkbox'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from '@/components/ui/dialog'
import {
  Pagination,
  PaginationContent,
  PaginationItem,
} from '@/components/ui/pagination'

const loading = ref(false)
const saving = ref(false)
const roles = ref<RoleInfo[]>([])
const total = ref(0)
const pageNo = ref(1)
const pageSize = ref(10)
const editorVisible = ref(false)
const editingRoleId = ref<number | null>(null)
const permissionDialogVisible = ref(false)
const permissionLoading = ref(false)
const permissionSaving = ref(false)
const permissions = ref<PermissionInfo[]>([])
const selectedPermissionIds = ref<number[]>([])
const permissionRole = ref<RoleInfo | null>(null)

const form = reactive<RoleRequest>({
  role_name: '',
  role_code: '',
  role_level: 100,
  description: '',
  status: 1,
})

const resetForm = () => {
  editingRoleId.value = null
  Object.assign(form, {
    role_name: '',
    role_code: '',
    role_level: 100,
    description: '',
    status: 1,
  })
}



const jumpPage = ref('1')

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

const permissionRows = computed(() => {
  const rows: Array<{ permission: PermissionInfo; level: number }> = []
  const walk = (items: PermissionInfo[], level = 0) => {
    items.forEach((permission) => {
      rows.push({ permission, level })
      if (permission.children?.length) {
        walk(permission.children, level + 1)
      }
    })
  }
  walk(permissions.value)
  return rows
})

const loadRoles = async () => {
  loading.value = true
  try {
    const result = await adminFoundationApi.getRoles({
      page_no: pageNo.value,
      page_size: pageSize.value,
    })
    roles.value = result.items || []
    total.value = Number(result.total || 0)
    jumpPage.value = String(pageNo.value)
  } finally {
    loading.value = false
  }
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value || p === pageNo.value) return
  pageNo.value = p
  loadRoles()
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > totalPages.value) {
    jumpPage.value = String(pageNo.value)
    return
  }
  changePage(p)
}

const openEditor = (role?: RoleInfo) => {
  resetForm()
  if (role) {
    editingRoleId.value = role.id
    Object.assign(form, {
      role_name: role.role_name,
      role_code: role.role_code,
      role_level: role.role_level ?? 100,
      description: role.description || '',
      status: role.status ?? 1,
    })
  }
  editorVisible.value = true
}

const collectPermissionIds = (permission: PermissionInfo): number[] => {
  const ids = [permission.id]
  permission.children?.forEach(child => {
    ids.push(...collectPermissionIds(child))
  })
  return ids
}

const openPermissionEditor = async (role: RoleInfo) => {
  permissionRole.value = role
  permissionDialogVisible.value = true
  permissionLoading.value = true
  try {
    const [permissionList, selectedIds] = await Promise.all([
      permissions.value.length ? Promise.resolve(permissions.value) : adminFoundationApi.getPermissions(),
      adminFoundationApi.getRolePermissionIds(role.id),
    ])
    permissions.value = permissionList
    selectedPermissionIds.value = selectedIds || []
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '权限数据加载失败')
  } finally {
    permissionLoading.value = false
  }
}

const togglePermission = (permission: PermissionInfo, checked: boolean) => {
  const ids = collectPermissionIds(permission)
  const selected = new Set(selectedPermissionIds.value)
  ids.forEach(id => {
    if (checked) {
      selected.add(id)
    } else {
      selected.delete(id)
    }
  })
  selectedPermissionIds.value = Array.from(selected)
}

const savePermissions = async () => {
  if (!permissionRole.value) return
  permissionSaving.value = true
  try {
    await adminFoundationApi.bindRolePermissions(permissionRole.value.id, selectedPermissionIds.value)
    toast.success('角色权限已保存')
    permissionDialogVisible.value = false
  } finally {
    permissionSaving.value = false
  }
}

const saveRole = async () => {
  const roleName = form.role_name.trim()
  const roleCode = form.role_code.trim().toUpperCase()
  if (!roleName || !roleCode) {
    toast.warning('请填写角色名称和角色编码')
    return
  }

  saving.value = true
  try {
    const payload: RoleRequest = {
      role_name: roleName,
      role_code: roleCode,
      role_level: form.role_level,
      description: form.description?.trim() || null,
      status: form.status,
    }
    if (editingRoleId.value) {
      await adminFoundationApi.updateRole(editingRoleId.value, payload)
      toast.success('角色已更新')
    } else {
      await adminFoundationApi.createRole(payload)
      toast.success('角色已创建')
    }
    editorVisible.value = false
    await loadRoles()
  } finally {
    saving.value = false
  }
}

const removeRole = async (role: RoleInfo) => {
  try {
    await confirm(`确认停用角色"${role.role_name}"吗？`, '停用角色', {
      confirmButtonText: '停用',
      cancelButtonText: '取消',
    })
    await adminFoundationApi.deleteRole(role.id)
    toast.success('角色已停用')
    await loadRoles()
  } catch (error) {
    if (error !== 'cancel') throw error
  }
}

const onPageChange = (page: number) => {
  pageNo.value = page
  loadRoles()
}

const handlePageSizeChange = () => {
  pageNo.value = 1
  loadRoles()
}

const onPageSizeChange = (val: unknown) => {
  pageSize.value = Number(val)
  handlePageSizeChange()
}

onMounted(loadRoles)
</script>

<style scoped>
.permission-row {
  display: flex;
  min-height: 44px;
  align-items: center;
  gap: 10px;
  border-bottom: 1px solid #eef2f7;
  padding-right: 16px;
}

.permission-row:last-child {
  border-bottom: 0;
}

.permission-name {
  color: #111827;
  font-size: 14px;
  font-weight: 600;
}

.permission-code {
  margin-left: auto;
  color: #94a3b8;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", "Courier New", monospace;
  font-size: 12px;
}
</style>
