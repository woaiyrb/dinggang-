<template>
  <div class="users-page">
    <PageHeader title="教师与管理员账号" subtitle="维护教师和管理员账号、所属分队及启用状态。" />
    <p class="mt-4 rounded-lg border border-emerald-100 bg-emerald-50 px-4 py-3 text-sm leading-7 text-emerald-800">学生个人宣传账号由对应教师在教师端“学生管理”中维护，每名学生使用独立账号登录和投稿。</p>

    <div class="users-layout">
      <main class="users-main">
        <section class="stat-grid">
          <article
            v-for="item in userStats"
            :key="item.label"
            class="stat-card"
            :style="{ '--accent': item.color, '--accent-bg': item.bg }"
          >
            <div class="stat-icon">
              <component :is="item.icon" class="h-[27px] w-[27px]" />
            </div>
            <div>
              <span class="stat-label">{{ item.label }}</span>
              <strong class="stat-value">{{ item.value }}</strong>
              <span class="stat-compare">
                {{ item.trendLabel }}
                <b :class="{ down: item.down }">{{ item.down ? '↓' : '↑' }} {{ item.trend }}</b>
              </span>
            </div>
          </article>
        </section>

        <section class="mb-4 mt-6 flex items-center justify-between">
          <div class="flex flex-wrap items-center gap-2">
            <div class="relative w-[320px]">
              <Search class="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                v-model="search"
                placeholder="搜索用户姓名 / 分队 / 手机号 / 学号 / 用户ID..."
                class="h-[38px] pl-9"
                @keyup.enter="fetchUsers"
              />
            </div>
            <Button variant="outline" class="h-[38px]" @click="fetchUsers">
              <Filter class="mr-1 h-4 w-4" />搜索
            </Button>
            <Button variant="outline" class="h-[38px]" @click="resetFilters">重置</Button>
            <span class="ml-2 whitespace-nowrap text-sm text-[#374151]">所属分队：</span>
            <Select v-model="filters.team">
              <SelectTrigger class="h-[38px] w-[140px]">
                <SelectValue placeholder="全部分队" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="ALL_FILTER_VALUE">全部分队</SelectItem>
                <SelectItem v-for="team in teamOptions" :key="team.id" :value="`team:${team.id}`">
                  {{ team.team_name }}
                </SelectItem>
              </SelectContent>
            </Select>
            <span class="ml-2 whitespace-nowrap text-sm text-[#374151]">状态：</span>
            <Select v-model="filters.status">
              <SelectTrigger class="h-[38px] w-[120px]">
                <SelectValue placeholder="全部状态" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="ALL_FILTER_VALUE">全部状态</SelectItem>
                <SelectItem value="1">正常</SelectItem>
                <SelectItem value="0">禁用</SelectItem>
              </SelectContent>
            </Select>
          </div>
          <Button class="h-[38px]" @click="openUserEditor()">
            <Plus class="mr-1 h-4 w-4" />新增教师 / 管理员
          </Button>
        </section>

        <div
          v-for="(role, index) in roleOptions"
          :key="role.role_code"
          :class="['mt-8 overflow-hidden rounded-xl border shadow-sm', getRoleTheme(index).container]"
        >
          <div :class="['border-b px-6 py-4', getRoleTheme(index).header]">
            <h2 class="text-xl font-bold">{{ role.role_name }}</h2>
          </div>
          <div class="bg-white/80 p-4">
            <template v-if="getUsersByRole(role.role_code).length > 0">
              <table class="w-full table-fixed text-sm text-gray-700">
                <thead class="border-b bg-[#fbfcfd] text-center font-bold text-gray-900">
                  <tr>
                    <th class="w-[5%] px-6 py-4 text-left">
                      <Checkbox
                        :checked="isAllRoleSelected(role.role_code)"
                        :indeterminate="isSomeRoleSelected(role.role_code) && !isAllRoleSelected(role.role_code)"
                        @update:checked="toggleSelectAllRole(role.role_code, Boolean($event))"
                      />
                    </th>
                    <th class="w-[25%] px-4 py-4 text-left">用户</th>
                    <th class="w-[20%] px-4 py-4 text-center">所属分队</th>
                    <th class="w-[20%] px-4 py-4 text-center">审核权限</th>
                    <th class="w-[10%] px-4 py-4 text-center">启用状态</th>
                    <th class="w-[10%] px-4 py-4 text-center">最近登录</th>
                    <th class="w-[10%] px-4 py-4 text-center">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="user in getPaginatedUsersByRole(role.role_code)"
                    :key="user.userId"
                    class="border-b text-center transition-colors hover:bg-[#f9fafb]"
                  >
                    <td class="px-6 py-4 text-left">
                      <Checkbox
                        :checked="selectedIds.includes(user.userId)"
                        @update:checked="toggleSelectOne(user.userId, Boolean($event))"
                      />
                    </td>
                    <td class="px-4 py-4 text-left">
                      <div class="user-cell">
                        <Avatar>
                          <AvatarImage :src="user.avatar" :alt="user.name" />
                          <AvatarFallback class="text-xs">{{ user.name.charAt(0) }}</AvatarFallback>
                        </Avatar>
                        <div>
                          <strong>{{ user.name }}</strong>
                          <small>账号：{{ user.id }}</small>
                          <small>手机：{{ user.phone }}</small>
                        </div>
                      </div>
                    </td>
                    <td class="px-4 py-4">{{ user.team }}</td>
                    <td class="audit-level px-4 py-4" v-html="user.auditLevel"></td>
                    <td class="px-4 py-4">
                      <span class="status-chip" :class="user.statusTone">{{ user.status }}</span>
                    </td>
                    <td class="px-4 py-4">
                      <div class="login-cell">
                        <span>{{ user.lastLogin }}</span>
                      </div>
                    </td>
                    <td class="px-4 py-4">
                      <div class="flex justify-center gap-2">
                        <Button variant="outline" size="icon-sm" title="查看" @click="openUserViewer(user.userId)">
                          <Eye class="h-4 w-4" />
                        </Button>
                        <Button variant="outline" size="icon-sm" title="编辑" @click="openUserEditor(user.userId)">
                          <Pencil class="h-4 w-4" />
                        </Button>
                        <Button
                          variant="outline"
                          size="icon-sm"
                          :class="user.enabled ? 'border-orange-200 text-orange-600 hover:bg-orange-50' : 'border-green-200 text-green-600 hover:bg-green-50'"
                          :title="user.enabled ? '禁用' : '启用'"
                          @click="toggleUserStatus(user.userId, user.enabled ? 0 : 1)"
                        >
                          <Lock v-if="user.enabled" class="h-4 w-4" />
                          <Unlock v-else class="h-4 w-4" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>

              <div class="flex items-center justify-between border-t bg-white p-4" v-if="rolePageStates[role.role_code]">
                <div class="min-w-[120px] text-sm text-muted-foreground">
                  共 {{ getRoleTotal(role.role_code) }} 条
                </div>
                <div class="flex flex-1 items-center justify-center gap-2">
                  <Button
                    variant="outline"
                    size="icon-sm"
                    class="h-8 w-8"
                    :disabled="rolePageStates[role.role_code].pageNo <= 1"
                    @click="changeRolePage(role.role_code, rolePageStates[role.role_code].pageNo - 1)"
                  >
                    <ChevronLeft class="h-4 w-4" />
                  </Button>
                  <span class="whitespace-nowrap text-sm text-muted-foreground">第</span>
                  <Input
                    v-model="rolePageStates[role.role_code].jumpPage"
                    class="h-8 w-14 px-1 text-center"
                    @keyup.enter="handleRoleJumpPage(role.role_code)"
                    @blur="handleRoleJumpPage(role.role_code)"
                  />
                  <span class="whitespace-nowrap text-sm text-muted-foreground">
                    页 / 共 {{ getRoleTotalPages(role.role_code) }} 页
                  </span>
                  <Button
                    variant="outline"
                    size="icon-sm"
                    class="h-8 w-8"
                    :disabled="rolePageStates[role.role_code].pageNo >= getRoleTotalPages(role.role_code)"
                    @click="changeRolePage(role.role_code, rolePageStates[role.role_code].pageNo + 1)"
                  >
                    <ChevronRight class="h-4 w-4" />
                  </Button>
                </div>
                <div class="flex min-w-[120px] items-center justify-end gap-2">
                  <span class="text-sm text-muted-foreground">每页</span>
                  <Select :model-value="String(rolePageStates[role.role_code].pageSize)" @update:model-value="onRolePageSizeChange(role.role_code, $event)">
                    <SelectTrigger class="h-8 w-[100px]">
                      <SelectValue placeholder="10 条/页" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="10">10 条/页</SelectItem>
                      <SelectItem value="20">20 条/页</SelectItem>
                      <SelectItem value="50">50 条/页</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
              </div>
            </template>
            <div v-else class="rounded border border-dashed border-gray-200 bg-gray-50 px-4 py-4 text-center text-gray-500">
              暂无该角色的用户
            </div>
          </div>
        </div>
      </main>
    </div>

    <Dialog v-model:open="userDialogVisible">
      <DialogContent class="sm:max-w-[560px]">
        <DialogHeader>
          <DialogTitle>{{ userDialogReadonly ? '查看账号' : editingUserId ? '编辑账号' : '新增教师 / 管理员账号' }}</DialogTitle>
          <DialogDescription v-if="!userDialogReadonly">
            请填写用户信息，带 <span class="text-destructive">*</span> 为必填项
          </DialogDescription>
        </DialogHeader>

        <div class="grid gap-4 py-2">
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">用户名 <span class="text-destructive">*</span></Label>
            <Input v-model="userForm.username" :disabled="userDialogReadonly || Boolean(editingUserId)" placeholder="请输入用户名" />
          </div>
          <div v-if="!editingUserId" class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">密码 <span class="text-destructive">*</span></Label>
            <Input v-model="userForm.password" :disabled="userDialogReadonly" type="password" autocomplete="new-password" placeholder="至少 6 个字符，最多 72 字节" />
          </div>
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">昵称 <span class="text-destructive">*</span></Label>
            <Input v-model="userForm.nickname" :disabled="userDialogReadonly" placeholder="请输入昵称" />
          </div>
          <div class="grid grid-cols-[86px_1fr] items-start gap-4">
            <Label class="pt-2 text-right">头像</Label>
            <div class="flex items-center gap-3">
              <div
                class="avatar-uploader"
                :class="{ 'cursor-pointer hover:border-[#18c752]': !userDialogReadonly && !uploadingAvatar }"
                @click="triggerUpload"
              >
                <img v-if="userForm.avatar_url" :src="userForm.avatar_url" class="avatar-preview" alt="用户头像" />
                <div v-else class="avatar-placeholder">
                  <Plus class="h-6 w-6 text-[#8a94a3]" />
                </div>
              </div>
              <input
                ref="fileInputRef"
                type="file"
                accept="image/png,image/jpeg,image/webp"
                class="hidden"
                @change="onFileSelected"
              />
              <div class="grid gap-1.5 text-xs text-[#6b7280]">
                <Button
                  v-if="userForm.avatar_url && !userDialogReadonly"
                  variant="link"
                  size="sm"
                  class="h-auto p-0 text-destructive"
                  @click="clearAvatar"
                >
                  移除头像
                </Button>
                <span>{{ uploadingAvatar ? '上传中...' : '支持 JPG、PNG、WebP，大小不超过 2MB' }}</span>
              </div>
            </div>
          </div>
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">手机号</Label>
            <Input v-model="userForm.phone" :disabled="userDialogReadonly" placeholder="请输入手机号" />
          </div>
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">角色 <span class="text-destructive">*</span></Label>
            <Select v-model="userForm.role_id" :disabled="userDialogReadonly">
              <SelectTrigger>
                <SelectValue placeholder="选择角色" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem v-for="role in roleOptions" :key="role.id" :value="role.id">
                  {{ role.role_name }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">分队</Label>
            <Select v-model="userForm.team_id" :disabled="userDialogReadonly">
              <SelectTrigger>
                <SelectValue placeholder="选择分队" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem v-for="team in teamOptions" :key="team.id" :value="team.id">
                  {{ team.team_name }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>
          <div class="grid grid-cols-[86px_1fr] items-center gap-4">
            <Label class="text-right">状态</Label>
            <div class="flex gap-2">
              <Button
                type="button"
                :variant="userForm.status === 1 ? 'default' : 'outline'"
                size="sm"
                :disabled="userDialogReadonly"
                @click="userForm.status = 1"
              >
                正常
              </Button>
              <Button
                type="button"
                :variant="userForm.status === 0 ? 'default' : 'outline'"
                size="sm"
                :disabled="userDialogReadonly"
                @click="userForm.status = 0"
              >
                禁用
              </Button>
            </div>
          </div>
        </div>

        <DialogFooter>
          <Button variant="outline" @click="userDialogVisible = false">{{ userDialogReadonly ? '关闭' : '取消' }}</Button>
          <Button v-if="!userDialogReadonly" :disabled="savingUser" @click="saveUser">{{ savingUser ? '保存中...' : '保存' }}</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  CheckCircle,
  ChevronLeft,
  ChevronRight,
  Eye,
  Filter,
  Lock,
  Pencil,
  Plus,
  Search,
  TrendingUp,
  Unlock,
  Users,
  XCircle,
} from 'lucide-vue-next'
import PageHeader from '@/components/PageHeader.vue'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { adminFoundationApi, type RoleInfo, type TeamInfo, type UserInfo } from '@/api/adminFoundation'
import { passwordValidationError } from '@/utils/password'
import { loadAllPages } from '@/utils/pagination'
import { getAuditPermissions, type AuditPermission } from '@/api/auditPermission'
import { confirm } from '@/lib/confirm'
import { toast } from '@/lib/toast'

interface DisplayUserRow {
  roleCode: string | null
  userId: number
  name: string
  id: string
  phone: string
  role: string
  team: string
  auditLevel: string
  enabled: boolean
  status: string
  statusTone: string
  lastLogin: string
  avatar: string
}

interface RolePageState {
  pageNo: number
  pageSize: number
  jumpPage: string
  total: number
  items: UserInfo[]
}

const ALL_FILTER_VALUE = 'all'
const studentRoleCodes = new Set(['STUDENT', 'INTERN', 'STUDENT_CAPTAIN'])

const search = ref('')
const selectedIds = ref<number[]>([])
const filters = ref<{ team: string; status: string }>({
  team: ALL_FILTER_VALUE,
  status: ALL_FILTER_VALUE,
})

const rawAuditPermissions = ref<AuditPermission[]>([])
const roleOptions = ref<RoleInfo[]>([])
const teamOptions = ref<TeamInfo[]>([])
const rolePageStates = ref<Record<string, RolePageState>>({})

const userDialogVisible = ref(false)
const userDialogReadonly = ref(false)
const editingUserId = ref<number | null>(null)
const savingUser = ref(false)
const uploadingAvatar = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)

const userForm = ref({
  username: '',
  password: '',
  nickname: '',
  avatar_url: '',
  phone: '',
  role_id: undefined as number | undefined,
  team_id: undefined as number | undefined,
  region_id: undefined as number | undefined,
  status: 1,
})

const userPage = ref({
  total: 0,
})

const userStats = computed(() => [
  {
    label: '教师与管理员账号',
    value: userPage.value.total.toLocaleString(),
    trendLabel: '当前筛选',
    trend: '后端统计',
    icon: Users,
    color: '#20c75a',
    bg: '#dcf8e7',
  },
  {
    label: '正常状态',
    value: filters.value.status === '1' ? userPage.value.total.toLocaleString() : '—',
    trendLabel: '筛选状态',
    trend: filters.value.status === '1' ? '仅正常' : '全部',
    icon: TrendingUp,
    color: '#20c75a',
    bg: '#dcf8e7',
  },
  {
    label: '禁用状态',
    value: filters.value.status === '0' ? userPage.value.total.toLocaleString() : '—',
    trendLabel: '筛选状态',
    trend: filters.value.status === '0' ? '仅禁用' : '全部',
    icon: CheckCircle,
    color: '#f39c12',
    bg: '#fff1d9',
    down: true,
  },
  {
    label: '权限异常提醒',
    value: '—',
    trendLabel: '待补分析',
    trend: '未接入',
    icon: XCircle,
    color: '#f0444f',
    bg: '#ffe4ea',
  },
])

const buildBaseQuery = () => ({
  keyword: search.value.trim() || undefined,
  team_id: filters.value.team === ALL_FILTER_VALUE ? undefined : Number(filters.value.team.replace('team:', '')),
  status: filters.value.status === ALL_FILTER_VALUE ? undefined : Number(filters.value.status),
})

const ensureRolePageStates = () => {
  roleOptions.value.forEach((role) => {
    if (!rolePageStates.value[role.role_code]) {
      rolePageStates.value[role.role_code] = {
        pageNo: 1,
        pageSize: 10,
        jumpPage: '1',
        total: 0,
        items: [],
      }
    }
  })
}

const fetchOptions = async () => {
  const [roles, teams] = await Promise.all([
    loadAllPages(pageNo => adminFoundationApi.getRoles({ page_no: pageNo, page_size: 100 })),
    loadAllPages(pageNo => adminFoundationApi.getTeams({ page_no: pageNo, page_size: 100 })),
  ])
  roleOptions.value = roles.filter(role => !studentRoleCodes.has(role.role_code))
  teamOptions.value = teams
  ensureRolePageStates()
}

const loadRoleUsers = async (roleCode: string) => {
  const state = rolePageStates.value[roleCode]
  const result = await adminFoundationApi.getUsers({
    ...buildBaseQuery(),
    role_code: roleCode,
    page_no: state.pageNo,
    page_size: state.pageSize,
  })
  const safeTotalPages = Math.max(1, Math.ceil(result.total / result.page_size))
  if (result.total > 0 && result.items.length === 0 && result.page_no > safeTotalPages) {
    state.pageNo = safeTotalPages
    state.jumpPage = String(safeTotalPages)
    return loadRoleUsers(roleCode)
  }
  state.items = result.items
  state.total = result.total
  state.pageNo = result.page_no
  state.pageSize = result.page_size
  state.jumpPage = String(result.page_no)
}

const fetchUsers = async () => {
  if (!roleOptions.value.length) {
    await fetchOptions()
  }
  selectedIds.value = []
  const [permissionsResult] = await Promise.all([
    getAuditPermissions(),
    Promise.all(roleOptions.value.map((role) => loadRoleUsers(role.role_code))),
  ])
  userPage.value.total = roleOptions.value.reduce((sum, role) => sum + (rolePageStates.value[role.role_code]?.total || 0), 0)
  rawAuditPermissions.value = permissionsResult.data.data
}

const getUsersByRole = (roleCode: string | null) => {
  if (!roleCode) return []
  return rolePageStates.value[roleCode]?.items || []
}

const getRoleTotal = (roleCode: string | null) => {
  if (!roleCode) return 0
  return rolePageStates.value[roleCode]?.total || 0
}

const getRoleTotalPages = (roleCode: string | null) => {
  if (!roleCode) return 1
  const state = rolePageStates.value[roleCode]
  if (!state) return 1
  return Math.max(1, Math.ceil(state.total / state.pageSize))
}

const resolveRoleTone = (roleCode: string | null) => {
  if (roleCode === 'SYSTEM_ADMIN' || roleCode === 'DEPARTMENT_ADMIN' || roleCode === 'PROPAGANDA_ADMIN') return 'red'
  if (roleCode === 'INSTRUCTOR' || roleCode === 'STUDENT_ADMIN') return 'blue'
  if (roleCode === 'REGION_DIRECTOR' || roleCode === 'STUDENT_CAPTAIN') return 'yellow'
  return 'gray'
}

const resolveAuditLevel = (userId: number) => {
  const permissions = rawAuditPermissions.value.filter((item) => item.user_id === userId)
  if (!permissions.length) return '—'

  const levelNames: Record<number, string> = {
    0: 'L0: AI审核',
    1: 'L1: 分队宣传员',
    2: 'L2: 驻县教师',
    3: 'L3: 中心宣传员',
    4: 'L4: 新闻宣传负责人',
    5: 'L5: 中心负责人',
  }

  return permissions
    .map((item) => {
      let text = levelNames[item.audit_level] || `层级 ${item.audit_level}`
      if (item.target_team_id) {
        const team = teamOptions.value.find((candidate) => candidate.id === item.target_team_id)
        if (team) {
          text += ` <span class="text-xs text-gray-500">(${team.team_name})</span>`
        }
      } else if (item.audit_level > 0 && item.audit_level < 6) {
        text += ' <span class="text-xs text-gray-500">(全局)</span>'
      }
      return text
    })
    .join('<br />')
}

const formatLastLogin = (value: string | null) => {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (num: number) => num.toString().padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

const mapUserToRow = (user: UserInfo): DisplayUserRow => ({
  roleCode: user.role_code,
  userId: user.id,
  name: user.nickname || user.username,
  id: user.username || '—',
  phone: user.phone || '—',
  role: user.role_name || '—',
  team: user.team_name || user.region_name || '—',
  auditLevel: resolveAuditLevel(user.id),
  enabled: user.status === 1,
  status: user.status === 1 ? '已启用' : '已禁用',
  statusTone: user.status === 1 ? 'green' : 'orange',
  lastLogin: formatLastLogin(user.last_login_time),
  avatar: user.avatar_url || '',
})

const getPaginatedUsersByRole = (roleCode: string | null) => {
  return getUsersByRole(roleCode).map(mapUserToRow)
}

const toggleSelectOne = (userId: number, checked: boolean) => {
  if (checked) {
    if (!selectedIds.value.includes(userId)) {
      selectedIds.value = [...selectedIds.value, userId]
    }
    return
  }
  selectedIds.value = selectedIds.value.filter((id) => id !== userId)
}

const isAllRoleSelected = (roleCode: string | null) => {
  const users = getUsersByRole(roleCode)
  return users.length > 0 && users.every((user) => selectedIds.value.includes(user.id))
}

const isSomeRoleSelected = (roleCode: string | null) => {
  const users = getUsersByRole(roleCode)
  return users.some((user) => selectedIds.value.includes(user.id))
}

const toggleSelectAllRole = (roleCode: string | null, checked: boolean) => {
  const userIds = getUsersByRole(roleCode).map((user) => user.id)
  if (checked) {
    selectedIds.value = Array.from(new Set([...selectedIds.value, ...userIds]))
    return
  }
  selectedIds.value = selectedIds.value.filter((id) => !userIds.includes(id))
}

const changeRolePage = async (roleCode: string | null, page: number) => {
  if (!roleCode) return
  const state = rolePageStates.value[roleCode]
  const totalPages = getRoleTotalPages(roleCode)
  if (!state || page < 1 || page > totalPages || page === state.pageNo) return
  state.pageNo = page
  state.jumpPage = String(page)
  await loadRoleUsers(roleCode)
}

const handleRoleJumpPage = async (roleCode: string | null) => {
  if (!roleCode) return
  const state = rolePageStates.value[roleCode]
  if (!state) return
  const page = Number(state.jumpPage)
  const totalPages = getRoleTotalPages(roleCode)
  if (!Number.isInteger(page) || page < 1 || page > totalPages) {
    state.jumpPage = String(state.pageNo)
    return
  }
  await changeRolePage(roleCode, page)
}

const onRolePageSizeChange = async (roleCode: string | null, val: unknown) => {
  if (!roleCode || !val) return
  const state = rolePageStates.value[roleCode]
  if (!state) return
  state.pageSize = Number(val)
  state.pageNo = 1
  state.jumpPage = '1'
  await loadRoleUsers(roleCode)
}

const resetFilters = async () => {
  search.value = ''
  filters.value = { team: ALL_FILTER_VALUE, status: ALL_FILTER_VALUE }
  await fetchUsers()
}

const fillUserForm = (user: UserInfo) => {
  userForm.value = {
    username: user.username,
    password: '',
    nickname: user.nickname || user.username,
    avatar_url: user.avatar_url || '',
    phone: user.phone || '',
    role_id: user.role_id || roleOptions.value[0]?.id,
    team_id: user.team_id || undefined,
    region_id: user.region_id || undefined,
    status: user.status,
  }
}

const openUserViewer = async (userId: number) => {
  const user = await adminFoundationApi.getUser(userId)
  if (studentRoleCodes.has(user.role_code || '')) {
    userDialogVisible.value = false
    toast.info('学生账号请由对应教师在“学生管理”中维护')
    return
  }
  fillUserForm(user)
  editingUserId.value = userId
  userDialogReadonly.value = true
  userDialogVisible.value = true
}

const openUserEditor = async (userId?: number) => {
  userDialogReadonly.value = false
  editingUserId.value = userId || null
  if (userId) {
    const user = await adminFoundationApi.getUser(userId)
    if (studentRoleCodes.has(user.role_code || '')) {
      userDialogVisible.value = false
      editingUserId.value = null
      toast.info('学生账号请由对应教师在“学生管理”中维护')
      return
    }
    fillUserForm(user)
  } else {
    userForm.value = {
      username: '',
      password: '',
      nickname: '',
      avatar_url: '',
      phone: '',
      role_id: roleOptions.value[0]?.id,
      team_id: undefined,
      region_id: undefined,
      status: 1,
    }
  }
  userDialogVisible.value = true
}

const saveUser = async () => {
  if (savingUser.value) return
  const selectedRole = roleOptions.value.find(role => role.id === userForm.value.role_id)
  if (!selectedRole || studentRoleCodes.has(selectedRole.role_code)) {
    toast.warning('请选择教师或管理员角色，学生账号由对应教师管理')
    return
  }
  if (!userForm.value.username.trim() || !userForm.value.nickname.trim() || !userForm.value.role_id) {
    toast.warning('请填写用户名、昵称和角色')
    return
  }
  if (!editingUserId.value && !userForm.value.password) {
    toast.warning('新增用户请填写密码')
    return
  }
  const password = userForm.value.password.trim()
  if (userForm.value.password) {
    const error = passwordValidationError(password)
    if (error) { toast.warning(error); return }
  }
  savingUser.value = true
  try {
    const payload = {
      username: userForm.value.username.trim(),
      password: password || undefined,
      nickname: userForm.value.nickname.trim(),
      avatar_url: userForm.value.avatar_url || null,
      phone: userForm.value.phone.trim() || null,
      role_id: userForm.value.role_id,
      team_id: userForm.value.team_id || null,
      region_id: userForm.value.region_id || null,
      status: userForm.value.status,
    }
    if (editingUserId.value) {
      await adminFoundationApi.updateUser(editingUserId.value, payload)
    } else {
      await adminFoundationApi.createUser(payload)
    }
    toast.success('用户已保存')
    userDialogVisible.value = false
    await fetchUsers()
  } finally {
    savingUser.value = false
  }
}

const triggerUpload = () => {
  if (userDialogReadonly.value || uploadingAvatar.value) return
  fileInputRef.value?.click()
}

const onFileSelected = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    toast.warning('头像仅支持 JPG、PNG 或 WebP')
    return
  }
  if (file.size / 1024 / 1024 > 2) {
    toast.warning('头像大小不能超过 2MB')
    return
  }
  uploadingAvatar.value = true
  try {
    const form = new FormData()
    form.append('file', file)
    form.append('biz_type', 'avatar')
    const result = await adminFoundationApi.uploadAttachment(form)
    userForm.value.avatar_url = result.url
    toast.success('头像已上传')
  } finally {
    uploadingAvatar.value = false
    if (fileInputRef.value) fileInputRef.value.value = ''
  }
}

const clearAvatar = () => {
  userForm.value.avatar_url = ''
}

const toggleUserStatus = async (userId: number, newStatus: number) => {
  try {
    await confirm(`确认${newStatus === 1 ? '启用' : '禁用'}该用户吗？`, '修改用户状态')
  } catch {
    return
  }
  await adminFoundationApi.updateUserStatus(userId, newStatus)
  toast.success('用户状态已更新')
  await fetchUsers()
}

const getRoleTheme = (index: number) => {
  const themes = [
    { container: 'bg-blue-50 border-blue-200', header: 'bg-blue-100/50 border-blue-200 text-blue-900' },
    { container: 'bg-emerald-50 border-emerald-200', header: 'bg-emerald-100/50 border-emerald-200 text-emerald-900' },
    { container: 'bg-purple-50 border-purple-200', header: 'bg-purple-100/50 border-purple-200 text-purple-900' },
    { container: 'bg-amber-50 border-amber-200', header: 'bg-amber-100/50 border-amber-200 text-amber-900' },
    { container: 'bg-rose-50 border-rose-200', header: 'bg-rose-100/50 border-rose-200 text-rose-900' },
    { container: 'bg-indigo-50 border-indigo-200', header: 'bg-indigo-100/50 border-indigo-200 text-indigo-900' },
    { container: 'bg-cyan-50 border-cyan-200', header: 'bg-cyan-100/50 border-cyan-200 text-cyan-900' },
  ]
  return themes[index % themes.length]
}

onMounted(async () => {
  await fetchOptions()
  await fetchUsers()
})
</script>

<style scoped lang="scss">
.users-page {
  color: #111827;

  :deep(.page-header) {
    margin-bottom: 28px;
  }

  :deep(.page-header .title) {
    font-family: var(--font-sans);
    font-size: 23px;
    font-weight: 800;
    letter-spacing: 0;
  }

  :deep(.page-header .subtitle) {
    margin-top: 8px;
    color: #4b5563;
    font-size: 14px;
  }
}

.users-layout {
  display: grid;
  grid-template-columns: 1fr;
  gap: 20px;
}

.users-main {
  min-width: 0;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  min-height: 128px;
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 24px 22px;
  border: 1px solid #e7ebf0;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);

  .stat-icon {
    width: 58px;
    height: 58px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    background: var(--accent-bg);
    color: var(--accent);
  }
}

.stat-label {
  display: block;
  color: #6b7280;
  font-size: 14px;
}

.stat-value {
  display: block;
  margin-top: 8px;
  font-size: 26px;
  font-weight: 800;
  line-height: 1;
}

.stat-compare {
  display: block;
  margin-top: 16px;
  color: #6b7280;
  font-size: 13px;

  b {
    margin-left: 4px;
    color: #16b84f;

    &.down {
      color: #13b85a;
    }
  }
}

.avatar-uploader {
  width: 86px;
  height: 86px;
  display: grid;
  place-items: center;
  overflow: hidden;
  border: 1px dashed #cfd8e3;
  border-radius: 8px;
  background: #fbfcfd;
  transition: border-color 0.2s ease;
}

.avatar-preview {
  display: block;
  width: 86px;
  height: 86px;
  object-fit: cover;
}

.avatar-placeholder {
  display: grid;
  place-items: center;
  width: 86px;
  height: 86px;
}

.user-cell {
  display: inline-flex;
  align-items: center;
  justify-content: flex-start;
  gap: 12px;
  min-width: 220px;
  text-align: left;
  vertical-align: middle;

  strong {
    display: block;
    color: #111827;
    font-size: 14px;
  }

  small {
    display: block;
    margin-top: 4px;
    color: #6b7280;
    font-size: 12px;
  }
}

.status-chip {
  display: inline-flex;
  align-items: center;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.status-chip.green {
  background: #daf9e6;
  color: #16a34a;
}

.status-chip.orange {
  background: #fff1d9;
  color: #f09600;
}

.audit-level {
  line-height: 1.6;
}

.login-cell {
  display: grid;
  justify-items: center;
  gap: 5px;
}
</style>
